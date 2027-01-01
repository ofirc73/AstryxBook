# Astryxbook Fork Changes

Changes specific to this fork, kept separate from `CHANGE.md` (upstream's
own changelog) to avoid merge conflicts on a file eepiemi actively maintains
— same reasoning as `brand_strings.xml` being split out from `strings.xml`.

Organized by area rather than by release tag, since auto-versioning bumps a
patch version on every merged commit (`fix:`/`chore:`/etc.) — a per-tag log
would mostly be noise. See GitHub Releases for the actual per-version diffs.

The fork's own code is in package `com.astryx.book` (moved there in v1.36.5: 48 app files, 35 unit
tests, 45 instrumented tests); upstream's files stay in `com.eepiemi.materialbook`, so upstream
merges don't touch the move. The Facebook notifications job is re-enqueued with
`ExistingPeriodicWorkPolicy.UPDATE`, so a job an older version saved under the old worker class is
rewritten to the new one, keeping its schedule.

## Rebrand

- Renamed to **Astryxbook**: `applicationId` (`com.astryx.book`), display
  name, and an original "A" monogram launcher icon in Facebook blue — not
  Facebook's own trademarked logo, to avoid impersonation/trademark issues.
- Restyled to match **Facebook's own original Android look**: Material You
  theming and AMOLED Black now ship **off by default** (previously on),
  using Facebook's native blue instead of wallpaper-derived colors. Both
  remain available as opt-in toggles.
- Fixed `-v31`/`-night-v31` resource variants that were pulling Android's
  dynamic `system_accent1_*` colors into both native chrome *and* the
  launcher icon itself, unconditionally — bypassing the above default
  entirely on API 31+ devices.
- Native typography (splash, settings sheet, dialogs) tightened to a
  denser, more Facebook-like scale.
- Removed the Buy Me a Coffee button/link and `FUNDING.yml` entry — not
  relevant to this fork.
- Local badge assets (`download.svg`, `open_issue.svg`) and the store
  listing icon/banner recolored to match; downloads badge swapped from an
  opaque third-party worker to a themed, GitHub-API-backed shields.io badge.
- README Screenshots section (`assets/screenshots/`): a Page at 100% and 130% page zoom,
  Picture-in-Picture, and Settings, taken on the emulator with public NASA content.
- README banner (the store feature graphic) now shows what sets this fork
  apart: Picture-in-Picture, lock-screen audio, in-app Messages and notifications chips, and a
  second row for app lock, Messenger calls, share to Facebook, text wrap and page zoom (with a small
  drop shadow), under the original tagline. The README also gained a License section (GPL-3.0, as
  upstream) with the fork's copyright line.
- `NOTICE.md` adds GPL-3.0 section 7 terms for this fork's own material: no
  trademark rights to the Astryxbook name and logo, and modified versions must
  use their own name, logo and application ID and keep the author notices.
- Weekly download history: `download-stats.yml` appends each release's
  GitHub download count to `downloads.csv` on the data-only `stats` branch
  (Mondays, or on demand from the Actions tab). No tracking in the app.
- The README's downloads badge shows the total of all releases: `download-badge.yml` adds them up
  every 3 hours into `badge.json` on the `stats` branch, read by a shields.io endpoint badge.
  shields.io's own GitHub downloads badge counted only the newest 100 releases (115 of 121 at
  110 releases) and now and then showed "invalid".
- A "Get it on Obtainium" badge next to Download in the README adds the repo to Obtainium in one
  tap (through Obtainium's web redirect), which then installs each GitHub release as an update.

## Localization

- Added a complete Hebrew (`עברית`) locale, including Astryxbook branding.
- Ported the upstream Italian translation into a fork-safe locale with Astryxbook
  branding and current PiP ratio strings.
- Updated every existing translated locale with the new PiP aspect-ratio
  title and options.
- Pulled the upstream Traditional Chinese (`zh-rTW`) update: clipboard copy and
  Material You strings, without upstream's Materialbook-branded strings.
- Translated all of the fork's own strings (settings, app lock and privacy, notifications,
  links, downloads, sharing into Facebook…) into Arabic, Bengali, German, Spanish, French,
  Italian, Portuguese and Traditional Chinese, with each language's plural forms. They
  showed in English in those languages until now.
- Indonesian (`in`): upstream's new translation, merged from upstream without its
  Materialbook-branded strings, plus the fork's own strings and its additions to `strings.xml`
  (PiP, Messages in desktop mode, keep screen on…), so the whole app is in Indonesian.
- Polish (`pl`): upstream's translation (until now an empty file) merged the same way: its
  Materialbook-branded and unused strings left out, the fork's own strings and its additions to
  `strings.xml` translated, with Polish plural forms (one, few, many), so the whole app is in
  Polish.

## Android compatibility

- Raised the minimum supported Android version to 8.0 (API level 26).
- Removed the obsolete pre-API 26 launcher-icon fallback; supported installs
  now resolve the adaptive icon from the base `mipmap-anydpi` resources.
- Backups (Google cloud backup, device-to-device transfer and `adb backup`) now
  carry only the app's settings. The Facebook login (the WebView's cookies) and
  caches stay on the phone, so a restored or new phone starts logged out.
- The page scripts need Android System WebView 80 or newer (they use optional chaining). On an
  older one, found on Android 8/9 phones without Play updates, most of them don't run and the app
  half-works; it now says so when it starts and offers the WebView's Play Store page (Update /
  Not now, once per start). Older WebViews aren't otherwise supported. Covered by
  `WebViewVersionTest`.
- 2026-12-22: **the app needs Android 10 (API level 29) or newer**, up from 8.0. A phone on Android 8
  or 9 keeps the version it has and gets no more updates. Downloads failed there (the app never asked
  for the storage permission). Gone with them: that permission, the old way to save a download
  (`DownloadBridge.kt`), app lock's screen-lock confirmation for Android 8 (`AppLockController.kt`,
  `AppLock.kt`), and the signing check's lines for API 26 to 28 (`check-release-signer.sh`). Decision:
  docs/decisions/0008. Testing: the version checks the instrumented tests no longer need are out; no
  test or live check of its own, as nothing changes on Android 10 and newer.

## Default behavior changes

- Phones stay in portrait while browsing; only a video in fullscreen or the
  Messages layer can rotate (following the system auto-rotate setting), and
  leaving them returns to portrait. Facebook's mobile site doesn't handle a real
  landscape page: rotating made it skip the reel, and leaving fullscreen in
  landscape left an oversized still frame instead of the video (both also
  in Chrome). Tablets and other large screens (`smallestScreenWidthDp >=
  600`, the auto-desktop ones) still rotate freely.

- Auto desktop layout now triggers only on genuinely large screens
  (`smallestScreenWidthDp >= 600`), no longer on a phone that happens to be
  in landscape at app start. The automatic decision is computed at runtime
  and never persisted; only the user's own Desktop layout toggle is saved.
  Previously a phone launched once while sideways could get stuck in the
  desktop layout (desktop user agent, garbled Reels, broken PiP) until the
  user turned it off manually. A one-time migration unsticks such installs:
  a desktop setting that was written by the old auto logic is reset to off,
  while one the user chose themselves is kept.

## WebView

- Security: page scripts are no longer downloaded from GitHub at launch; the app
  always runs the copies bundled with it. Before, anyone able to push to `main`
  could inject code into every user's logged-in Facebook page on their next
  launch. Script updates now arrive with app updates, and launch no longer waits
  on the network for them.
- Settings while watching reels: the Reels viewer has its own top bar instead of
  Facebook's header, where the app's Settings button lives, so Settings couldn't be
  opened from there. `scripts.js` now adds a Settings button at the right end of that
  bar on reel pages whenever no other one is showing (it's hidden in PiP like the rest
  of the page).
- On the Reels tab the Settings gear sat on Facebook's tab bar, over its last tab (Marketplace):
  the phone shows the tab bar above the reel there. The gear now goes just below the tab bar
  whenever one is showing. Covered by `ReelsSettingsButtonJsTest` and the live check
  `theReelsSettingsGear_isShown_clearOfFacebooksTabBar` (the tab bar part untestable: the test
  account's reel page never has one).
- A reel's sound goes on while its comments are open, and Back picks the reel up where the sound
  got to, as in Facebook's app. m.facebook.com opens a reel's comments as a screen of their own: it
  stopped the reel and removed it, and Back started it again from the beginning.
  `reel_comments_audio.js` (main view) plays the reel's sound (its stream's audio track) from
  where the reel stopped when the comment button of a playing, unmuted reel is tapped (the button
  found by its icon, in any language), and moves the reel Back brings to the sound's position.
  Another page from the comments stops the sound; leaving the app pauses it until you come back.
  Covered by `ReelCommentsAudioJsTest` and the live check
  `aReelsComments_keepItsSoundPlaying_andBackPicksTheReelUpThere`.
- The sound in a reel's comments started the reel again from the beginning (v1.39.0): Facebook
  sets the reel back to 0 as it removes it, and the script read its position after that. The
  position is now kept while the reel is still on the page; the test and the live check tap a few
  seconds into the reel and check the sound starts there.
- No more break in the sound going into a reel's comments and back. The sound is fetched from the
  touch on the comment button and decoded with Web Audio, and starts the moment Facebook stops the
  reel, at the exact spot (an `<audio>` took 1-8 s to play after a seek on the emulator; going in
  now leaves 0-1 s there, about how long the fetch and decode take). On Back the sound plays on while
  Facebook loads the reel again; the reel, silenced through Web Audio (muted, Facebook's player
  stalled loading it), is moved once past the sound by as long as its last reload took, played a
  little slower or faster until in step, then heard again as the sound stops. The audio context is
  suspended while nothing plays through it.
- Going into a reel's comments the sound still cut for a moment (v1.39.2, on the phone): it started
  only once the script noticed the reel had stopped. It now plays silently in step with the reel as
  soon as it's decoded and fades in when Facebook calls the reel's `pause()` (on the emulator, in
  the same millisecond).
- Locking with a video in PiP still had a clear break on the phone (v1.39.6): the page's video
  stops the moment the page is hidden (Chromium stops it, whatever Facebook does), and the
  lock-screen player, started then, was heard 0.13 s later plus the phone's audio latency. It now
  plays the video's sound silently along with the page all through PiP (no notification, no effect
  on the page) and the lock only turns it up. Unlocking also put the video in slow motion for a
  moment the first time (the page's seek was quicker than guessed): the seek time is now kept.
- No more break in the sound when the phone locks or unlocks with a video in PiP (lock-screen
  audio). Locking: the page's video stops as the page is hidden, and the lock-screen player started
  only at the screen-off signal (0.5 s later on the phone) and then loaded the video's MP4 (2.1 s of
  silence in all on the emulator). It now starts the moment the page is hidden, from the video's
  sound loaded (paused, with no notification) when PiP started: 0.1 s on the emulator. Unlocking:
  the lock-screen player stopped first, and the page's video took 2.2 s to play again there. It
  now plays on until the page's video, started muted just past it, plays in step, then the two
  swap. The lock-screen sound is now the stream's own audio track (as loud as the video, unlike the
  MP4, and quick to load), which also loops without the half-second gap the MP4 had.
- The sound in a reel's comments was a little quieter than the reel (v1.39.3, on the phone): it came
  from the reel's MP4 (`data-video-url`), whose sound is quieter than the one Facebook's player
  streams (8.7 dB on the emulator's test reel). It's now the stream's own audio track (listed in the
  player's `data-extra`; the MP4 only when that's missing), which is also a much smaller download.
- Back from a reel's comments, the reel no longer plays in slow motion to get in step with the sound
  (seen as jitter on the phone, its speed changing every moment): landed ahead of the sound, it's held
  still until the sound gets there, a moment's still frame where the seek shows one anyway. The same
  for the video back from the lock screen.
- Going into a long video's comments, the sound came back only after a moment (0.8 s for a 165 s
  video on the phone): the app decoded the video's whole audio track first. A long sound (over
  40 s) is now first played from a slice of it, the 20 s around the video's position, decoded at
  once from the track's fragments, and the whole track takes over at the same spot when it's ready.
- A reel's sound in its comments works for a Page's videos too: the phone's Reels tab and the feed
  open many reels at the Page's own address (`/<page>/videos/<title>/<id>/`), where the comments'
  sound stopped at once (only `/reel/` pages were reels to it). Back no longer waits for a long
  video (over 90 s) to load from its start, which held it still for 3 s.
- Unlocking with a video in PiP gets the video in step with the lock-screen sound the same gentle
  way as a reel back from its comments: held still while ahead, a little faster for a moment while
  behind (it played at 0.5x or 1.5x until in step, which could show as slow motion).
  Both now use one page script for it, `video_catch_up.js`, each with its own remembered timing.
- Back from a reel's comments, a second time on the same reel, played the reel's own sound along
  with the comments' sound (v1.39.2-v1.39.7): Facebook brings the reel back in the same `<video>`,
  which Web Audio takes only once, so it couldn't be silenced again; its silencing is now kept on
  it. Back also looked uneven (v1.39.5-v1.39.7): the reel played from its start until Facebook had
  loaded it, then jumped, then played at half or 1.5x speed until in step. It's now held still while
  it loads, moved by the seek time kept from earlier Backs (a first guess of 0.3 s, not 0.8 s), held
  still again if it lands ahead until the sound gets there, and played a little faster if behind.
- A reel back from its comments froze at its start when it got to its end and started again
  (v1.39.2-v1.39.4, every time on the emulator once the reel had loaded whole). Facebook brings the
  reel back from its memory; moved to the sound's position before it had loaded its start, it loaded
  only from there on, and starting again, never loaded the start. The reel is now moved once loaded
  from its start to there (about a second after Back on the emulator; after 3 s anyway, for a long reel
  loaded as it plays), playing silenced from its start meanwhile.
- HTML5 fullscreen video support: the WebView's chrome client now implements
  `onShowCustomView` / `onHideCustomView`, so Facebook's fullscreen button
  shows the video in a real fullscreen overlay (system bars hidden, screen
  kept on, follows the system auto-rotate setting) instead of only enlarging
  it inside the page. Back exits fullscreen; system bars then return to the
  Immersive mode setting. Entering PiP while fullscreen shows the fullscreen
  view directly and skips PiP focus mode.
  Verified on device: rotating to landscape keeps the same video playing,
  letterboxed; PiP from fullscreen shows the video (not black), the PiP
  Play/Pause action works, and expanding PiP returns to fullscreen. File
  upload (photo picker) still works through the extended chrome client.
  Facebook offers its fullscreen button on landscape videos; portrait ones
  open in its own Reels-style viewer instead.
- PiP from fullscreen with the phone in landscape: WebView itself ends
  fullscreen right after PiP starts (the display turns to portrait for the
  home screen, which Chromium treats as rotating out of a fullscreen video).
  Facebook's viewer reacted to that by re-rendering at the PiP window size
  and discarding the video, so the PiP window went black and the app came
  back with the page squeezed to that size. While in PiP the page now
  doesn't see that `fullscreenchange`; focus mode is applied once
  fullscreen has ended, and on return the event is replayed once the window
  has settled, so Facebook lays out at the full size.
- Privacy fix: the upstream file-download hook in `scripts.js` saved every
  blob a page created to the public Downloads folder. On the desktop site
  that included the decrypted photos of every encrypted Messenger chat you
  opened. It now saves a blob only when the page starts a real download (a
  clicked `<a download>` link pointing at it). The app's own media download
  button is unaffected. Covered by `FileDownloadJsTest`.
- Security fix: any frame in the WebView (an ad or third-party iframe
  included) could call the download bridge and save any file type, an APK
  say, to Downloads without the user doing anything. Downloads now go
  through a message listener (`AstryxDownloads`) that only the main frame of
  a facebook.com/messenger.com page can reach, and only photos and videos are
  saved; anything else, or an image that doesn't decode, is refused with
  "Download failed". On a WebView without message listeners (older than 83)
  the old `DownloadBridge` interface remains, with the same photo/video
  limit. The scripts fall back to `DownloadBridge` so older app versions keep
  working with the scripts on `main`. Covered by `DownloadMimeTypeTest` and
  `FileDownloadJsTest`.
- Desktop layout: Back with a Messenger chat window open over the feed closed
  the app, because chat windows aren't marked as dialogs. Back now closes the
  chat window (the right-most visible button of its header, "Close chat" in
  any language). Covered by `BackHandlerJsTest`.
- Profile links opened as a full page (from another page or a link) failed with "Not
  supported": `m.facebook.com` answers them with a redirect to an `intent://` link for the
  Facebook app. The app now opens that link's web fallback (`S.browser_fallback_url`)
  itself when it's a Facebook page, so the profile shows in the app. `intent://` links are
  never used to launch the app they name; one with a non-Facebook web fallback opens that
  page externally. The "is this Facebook" check now matches only facebook.com /
  messenger.com hosts and their subdomains (the old pattern also accepted look-alike
  hosts and URLs that merely contained a Facebook address).
- Back no longer gets stuck on a reel. Facebook now also redirects full loads of a reel to its app
  (seen for one account, 2026-10-30, not the test account): when Back had to load a reel again
  (after Android restored the app, the history pages all load anew), that Back step was
  cancelled and the reel's web fallback opened as a new page on top, so every Back showed the same
  reel and added another copy of it. A Back step that bounces like that now counts as the step:
  the next Back goes on from the page it was going to (`BackHistory`). Back from a bounced reel also
  skips the earlier copies of the same reel left in a restored history. Covered by `BackHistoryTest` and the live check
  `backToAReelLoadedAgain_thenBack_endsOnThePageBeforeIt`.
- Sharing a memory from the Memories page (or posting from your own profile) now ends on the new
  post. m.facebook.com opens the new post itself only for a composer opened from
  Home; from elsewhere it went back to that page. The site never tells the page the new post's id,
  so after the composer's "Posted" snackbar `open_new_post.js` opens the user's profile and taps its
  newest post's time, which opens the post (Back: the profile, then the page shared from). Covered
  by `OpenNewPostJsTest` (posts from a group or a friend's profile left to Facebook) and the live
  check `aPagesNewestPost_opensFromItsTime`; where a post lands isn't checked live (the checks
  never post).
- ... in Facebook in Hebrew too. A post's time there is written between right-to-left marks, the
  closing one doubled ("5 ימים"), where English has left-to-right ones ("5d"): `open_new_post.js`
  found no post time and the profile stayed (read on the owner's phone, 2026-12-09, where the
  loosened pattern opened his newest post). Covered by `OpenNewPostJsTest` (a profile's posts in
  Hebrew). No live check: it would mean switching the test account's Facebook to Hebrew, which
  every other check reads in English.
- Back no longer does nothing while a page is loading. Back first asks the page (`scripts.js`
  `backHandlerNB`) whether it closes something of its own; a page whose scripts hadn't run yet
  gave no answer, and a busy page answered late or never, and Back was then ignored (found on
  GitHub's emulator by the live checks, 2026-10-30). Any answer but the page's own now steps back,
  and without one in time (3 s since 2026-12-18, 1.5 s before) Back steps back anyway. The app logs each Back step ("Back: …"). Covered
  by `PagesAndSettingsTest.back_onAPageWhoseScriptsHaventRun_stillGoesBack`.
- Back on the feed scrolls to the top and then leaves the app again where Facebook draws Home
  without the Home button's icon (GitHub's emulator, 2026-10-30): `scripts.js` `hasHomeTabs` also
  knows Home by its tab bar, the first tab selected and drawn as an icon (Feeds, also at "/", has
  text tabs). Covered by `OpenFeedsJsTest` and the live check
  `backOnTheFeed_scrollsToTheTop_thenLeavesTheApp`, which found it.
- Turning Desktop layout off no longer leaves the app on the desktop site. m.facebook.com answers a
  desktop browser with a permanent redirect to www.facebook.com, which the WebView caches; once
  Desktop layout (or a Messages layer page) had loaded an m.facebook.com address, the mobile view
  followed that cached redirect too, the start page included. When the mobile view lands on the
  desktop site, the app now clears the WebView's cache and opens the page on m.facebook.com, once
  per address (`mobileSiteUrl`). Found by the new live check
  `desktopLayout_showsTheDesktopFeed_andOffAgainTheMobileOne`; covered by `MobileSiteTest`.
- Security: a link in a post or ad can no longer send you straight into another app.
  Web, email and phone links open as before; any other kind (another app's deep link,
  `market:`, `sms:`…) first asks "Open in another app?" and shows the link. `javascript:`,
  `file:`, `content:` and `data:` links are refused. Links are sent with
  `CATEGORY_BROWSABLE`, so they only reach apps that accept links from a browser. Covered
  by `ExternalLinksTest`.
- Security: a link sent to the app (from another app or an explicit intent) opens only if
  it's a Facebook page or an fb.watch link, else the app opens at Home. Before, any URL
  could be loaded in the logged-in WebView, because the start page doesn't pass through
  the request interceptor. The "is this Facebook" check also no longer accepts a Facebook
  address in the user-info part (`https://facebook.com:443@other.example/` is
  other.example). Covered by `AppLinkUrlTest`.
- A Facebook link tapped in another app while Astryxbook is running now opens in the
  running app (`singleTask`, `onNewIntent`) instead of starting a second copy with its own
  WebView, page load and PiP state. Links opened this way go through the same Messages
  routing as at launch. Covered by `LinkHandlingManifestTest`.
- Android 12+: Facebook links open in the browser until the app is allowed to open them,
  since facebook.com can't verify for a third-party app (the useless `autoVerify` is
  gone). Settings has a new *Open Facebook links here* row that opens the system page
  where you turn them on.
- A download that Android refuses to save now says "Failed to save file" instead of
  showing nothing.
- Video and reel downloads work again. Facebook plays videos through Media Source
  Extensions, so the `<video>`'s source is a `blob:` URL the page can't fetch, and the
  download button failed silently. The button now downloads the player's own MP4
  (`data-video-url` on the `MVideo` container: one file with video and audio) and saves it
  as `video/mp4`. When a video has no such file, or fetching it fails, the app says "This
  video can't be downloaded".
- Two cold-start crashes ("WebView is not initialized"): the user-agent effect and the PiP
  layer refresh touched the WebView before it existed, which happens when the app starts
  with the screen off. Both now wait for it.
- Desktop layout: Back on the feed closed the app right away instead of
  scrolling to the top first. The check expected one dialog element on the
  feed at rest, which Facebook's desktop feed no longer has. Back now scrolls
  a scrolled feed to the top, and leaves the app from the top, as on mobile.
- The WebView's renderer process dying no longer closes the app. Android kills it to
  reclaim memory (mostly while the app is in the background, with a video in PiP or on the
  lock screen), and WebView's default then takes the app down with it. The app now replaces
  the WebView and reopens the page that was showing (Home if that isn't a Facebook page, or
  if the renderer was lost again within a minute); a fullscreen video leaves fullscreen. The
  Messages layer reopens at its page the same way. Logged as `Astryxbook`. Covered by
  `RendererRecoveryTest`. A WebView that takes over while in PiP is zoomed back out when PiP
  ends: its page was laid out at the PiP window's size and could stay zoomed in about 3x.
- Remove ads hides sponsored reels in every language Facebook labels them in. The label check
  matched whole words with `\b`, which in JavaScript knows only ASCII letters, so the Hebrew,
  Russian, Japanese, Hindi and other non-Latin labels on the list never matched. Labels now
  count when no letter, mark or digit touches them; the Hebrew `ממומן` was added, and two
  fragments that would now match ordinary words (Amharic `ተደረገ`, Hindi `प`) were dropped
  (their full labels stay). Covered by `ReelAdsJsTest`.
- A reel counts as an ad only when one of its spans is the label, not when a span mentions it:
  Facebook's reel ad label is a span of its own (`<span class="f19">Ad</span>` at the bottom left,
  next to a megaphone icon), "Ad" in English even with Facebook in Hebrew, checked on a phone.
  Before, a normal reel whose caption used a label word ("Ad", `במימון` "funded by") was hidden
  too. Icon glyphs, direction marks and separators around the label are ignored. Covered by
  `ReelAdsJsTest`.
- Remove ads, Hide suggested posts, Hide People you may know and Hide reels hide whole posts
  again on Home. Since 2026-10-30 Home draws each post as separate rows of its feed list (header,
  text, actions) instead of one card: Remove ads looked for the card (`data-dcm-id="1"`, now gone
  from Home) and hid nothing, and the Hide settings hid only the row holding what they look for
  (a suggested post's header, its text and buttons still showing). `scripts.js` `hideFeedPost`
  now hides all of a post's rows, the feed list's children sharing its
  `data-tracking-duration-id`, and the thin gap above it, in either layout (a post opened from a
  link still shows as one card). Covered by `FeedPostJsTest`.
- The feed's next posts are asked for thirty screens ahead (`feed_prefetch.js`, document start,
  main view). m.facebook.com asks for them only when the list's loading row (the grey placeholder
  at the bottom) is on screen: it watches the row with an IntersectionObserver without a margin.
  Read on the phone (2026-10-30): flinging down the feed reached the placeholder about 28 times in
  90 s, mostly for 0.5-1 s, up to 7 s, and since v1.38.0 hid whole posts (44% of that feed) each
  batch is shorter on screen, so it came up more often. The script watches the same row with a
  margin and passes that on to Facebook's own callback; other first-visibility marks (which log
  what the user saw) keep Facebook's timing. Covered by `FeedPrefetchJsTest`. The margin was three
  windows in v1.38.1, which made no visible difference: read on the phone again (2026-10-31, with
  nothing hidden), a batch of 7 posts is 3.5-6 screens tall and the server answers each ask in 2-7 s,
  one batch at a time, while a fast fling covers 3+ screens a second, so it reached the placeholder
  under a second after the early ask (12 times in 73 s). Hiding posts wasn't the cause: turning
  Hide suggested posts off changed nothing. Ten windows (v1.38.2) still left waits: recorded in
  the app (2026-11-01, 97 screens in about 160 s), 9 waits of 0.2-5.6 s, each 7-25 screens into a
  long scroll at 1.3-4 screens a second, after a pause that left only 3-14 screens loaded; the
  server averaged about 0.6 screens a second (half that feed's posts hidden) and sat idle for
  about 25 s of it. Thirty windows keeps the feed loading through those pauses (a batch is about
  230 KB), so the next scroll starts with more. A long fast scroll still outruns Facebook's
  server, and Facebook's feed ends after about 240 posts ("No more posts to fetch").
- An early ask for the feed's next posts that brings nothing is made once more after 9 s. Read on
  the phone with thirty windows (2026-11-01): early asks are answered in 0.7-1.4 s (slow ones up to
  8 s), but about once a session one brings nothing until the placeholder reaches the screen (35 s
  at the start of a session, 15 s in another), so the pause before it filled nothing. Facebook took
  repeated asks for the same row (11 in that session) without sending a post twice. At the feed's
  end the list stops growing, and it's asked again only once. Covered by `FeedPrefetchJsTest`.
- **Home that comes with no posts is loaded again** (`empty_home.js`, main view). Now and then
  m.facebook.com draws Home as for an account with nothing to show: no posts, a stories row with only
  Create story, and "Add friends to see more" (the user's phone, 2026-12-14 08:01; the feed was back
  by the evening). Home's posts are rows of its list with a `data-tracking-duration-id`, drawn a
  moment after the page loads (0.2-1 s on the emulator); the tab bar, composer and stories rows have
  none, and the feed's end cards carry a `data-on-first-visibility-action-id`, which posts don't. When
  Home's list has had no post and hasn't changed for 10 s on screen, the page is loaded again, at most once in
  10 minutes (sessionStorage), so a Home that's really empty isn't loaded over and over. Posts the
  app hides (Remove ads, Hide suggested posts) still count, so a Home whose every post is hidden is
  left alone. Each reload is logged (`Home came with no posts (N rows): loading it again` under
  `Astryxbook`). Tried in the app on the emulator by removing Home's posts over DevTools: logged and
  reloaded 10 s later, posts back. Only time on screen counts (v1.64.2): a Home loaded with the
  screen off gets its posts only once it's shown, and v1.64.1 loaded such a Home again the moment
  the phone was unlocked (the user's phone, 2026-12-14 20:28: window shown, reload 0.45 s later).
  Testing: `EmptyHomeJsTest` (an empty Home loaded again once, not again within 10 minutes; a Home
  whose only post is hidden, posts coming during the wait and another page left alone; a Home
  loaded off screen waits its whole time on screen, which failed on v1.64.1's script),
  `PageBridgeTest.emptyHome_isTaken_fromAnyPage`. Live:
  `theFeedsPosts_areWhatEmptyHomeCounts_andHomeLoadedAwayIsntLoadedAgain` (Home's posts still match
  the script's selector, the stories row doesn't, and a Home loaded with the app away isn't loaded
  again once shown, read in the app's log). On the emulator a Home loaded away gets its posts while
  away, so the live check passes on v1.64.1's script too: the page test is what catches that. The
  empty Home itself can't be brought on the test account.
- Reels: Facebook's blue "Open app" button showed in the top bar when *Download* was off (only
  `download_content.js` hid it). `scripts.js`, which always runs, now hides "Open app" buttons,
  found by their icon in any language. The copy button no longer shows on Reels pages: a Like
  there brought it up, and a reel (a video) has nothing to copy. Covered by `ReelsBarJsTest`.
- The copy button still showed on a reel opened from the feed, which opens at
  `/<page>/videos/<id>/` rather than `/reel/<id>/`: the copy button counted video pages as viewers
  and offered the video's poster. Video pages (`/videos/<id>`, `/watch`) no longer get the copy
  button.
- Memories in the feed ("5 years ago") opened each photo of a multi-photo post on its own (Facebook
  sends that viewer as "1 of 1"), so the post's other photos couldn't be reached. The mobile site
  gives no trace of the post there; Facebook's desktop page for the photo names it. When a
  memory's photo opens alone, the app now looks the post up (`PhotoPost.kt`, the desktop page
  fetched with the app's Facebook login, nothing kept) and opens it in the photo's place at that
  photo: the post's photos one under another, as tapping a photo of the post itself does
  (`memory_photos.js`). Back returns to the memory. Covered by `PhotoPostTest` and
  `MemoryPhotosJsTest`.
- Sharing a photo to Feed (or as the profile picture) when the share starts the app, e.g. from
  Samsung's Gallery with the app closed, ended on the feed with no composer. The share's page load
  merged with the app's first one, so the app never saw the fresh load it waited for and never
  handed the photos over. When no load starts within 2 s, the page showing now counts; and the
  photos are offered again on each page that finishes loading until they're taken (up to a
  minute), in case the first page is replaced.
- Sharing photos to Feed opens Facebook's composer right away: the app loads the composer page
  itself (`m.facebook.com/composer/`) and hands the photos to its Photos button, instead of going
  through Home's Photo button, where the composer opened only once Facebook had read the photos (a
  few seconds for a phone's full-size photo). A note ("Adding your photo…", in every language)
  shows over the composer until Facebook has drawn each photo's preview (at most 30 s).
- Facebook's "Facebook is better on the app" sheet (Get app / Not now), which it puts over the
  feed when the app opens, is pressed away with Not now (`scripts.js`). It's recognized by its
  shape (a dialog screen whose bottom sheet holds a picture, one title and two buttons, nothing to
  type in) and, where known, by its words: in English its title and "Not now", in Hebrew Facebook's
  "Not now" (its Hebrew title hasn't been seen yet). Since 2026-11-09 known words find it on any
  dialog screen without the shape check: it came up again over Reels and stayed (the shape check
  missed it, most likely its logo no longer an `<img>`). Known words make it certain; in other
  languages the shape alone counts, and only for a sheet that came up by itself: one that opens
  right after a tap (a confirmation the user asked for) is left alone. Covered by
  `AppPromptJsTest`. On 2026-12-16 it stayed over the phone's Reels tab again (v1.64.8) and didn't
  come back for a DevTools read, so its markup there is still unknown. The English sheet is now
  found wherever it sits: a "Not now" (by its `aria-label`, or a dialog screen's button showing it)
  whose nearest ancestor holding the title is short, as a sheet is (under 400 characters, so a post
  quoting the title isn't one). No dialog screen or bottom sheet is assumed. A sheet still on screen
  1.5 s after a press is pressed again, up to 3 times. The log (`Astryxbook`) says `App sheet
  pressed away` each time. A sheet that outlives every press logs `App sheet stayed after every
  press:` with its markup's shape (the button and its ancestors: tags, classes, roles, no text), so
  the next one tells why.
- v1.30.9's memory photos sometimes still opened alone: soon after the feed loads, Facebook may open
  the tapped photo as a new page, and the post the app found was answered to the feed's page, by
  then gone. The tap is now kept for the page (for 8 s), so the photo's own page asks for its post.
- A memory photo's lookup of its post is tried once more after a second when the download fails
  (no answer, a failed name lookup, a server error), as one did once on a phone; the photo then
  stayed on its own.
- Memory photos switch to their post faster (about 1 to 2 s sooner): the app stops reading
  Facebook's 2 MB desktop page once the photo's post has come in (about a third of the way), and
  taps the photo 0.3 s after the post appears rather than 1 s (the list's scroll is still put
  back at the photo if Facebook redraws it).
- A page's title was cut off mid-word next to the Settings gear (a post's comments read "Comr",
  a Page "NASA - National Aeronautics and Sp"). m.facebook.com cuts the title to fit the full bar
  on its server, adding its own "...", and the gear makes the title 44 px narrower. The title now
  ends with an ellipsis of its own, in its own font, wherever it no longer fits. Covered by
  `PageTitleJsTest`.
- Right-to-left languages (Hebrew, Arabic…): the Settings gears sit where they belong in
  Facebook's mirrored bars. On the feed the gear covered the Facebook logo (it's now beside
  Search and Menu on the left), on Reels it covered Back (now at the bar's left end), and on
  other pages it was missing (the mirrored Back arrow is another glyph, and the bar places its
  items from the right). Facebook mirrors its bars without setting the page's `dir`, so each gear
  follows its bar's own direction.
- The page scripts run as one evaluation, so an error in one stopped every script after it.
  On a photo opened directly (a link, a notification), Remove ads hit a label outside any post
  and the Download and Copy buttons never appeared. Each script now runs in its own `try` block,
  and Remove ads skips such labels. Covered by `BundledScriptsTest`.
- Downloading a reel saved a still image: the button looked for media entirely on screen, and a
  reel's video is taller than the screen. It now takes the media mostly on screen, the largest
  first (on Reels the neighbouring reels are in the page too), and a video's full MP4 (with sound)
  whenever its player has one. Covered by `MediaDownloadJsTest`.
- In PiP, a link the page sends out of the app by itself (logged out, Facebook pushes its app
  with `fb://` on load) is ignored: its "Open in another app?" dialog covered the video, and a
  page in PiP can't be tapped, so no such link is the user's.
- The "Open app" bar under a post's photos is hidden. Upstream's script hides Facebook's small
  bottom banners but skips Home's address, and Facebook opens a post's photos in-page, where the
  address stays Home's. On that address it now also hides a bar holding a single full-width
  button with only a label (any language); the comment box and other bars with icons or a text
  field stay.
- The Story creator is arranged for a phone-sized preview, with its tools above the bottom
  actions. **Create story** on the main feed and **Add story** from an existing Story open
  Astryxbook's creator instead of Facebook's prompt to open its app. When music is added, its sticker stays hidden while the track
  remains selected; there is no show/hide control. The tool row leaves extra space at the right
  so the **Alternative text** label does not touch the photo's edge. Facebook's AI-label control
  and disclosure are hidden if Facebook moves them outside the sidebar during posting, so they
  cannot spill into a vertical letter column. Covered by
  `AppPromptJsTest` and `StoryLayoutJsTest`.
- **Create story** on the feed opens the app's creator with Facebook in any language: it was found
  by its English label only. It's now also recognized as the first story-sized card on Home, in
  the stories tray right under the composer (Reels' cards further down never count).
- The AI label still showed as a column of letters beside Share while a story was posting: Facebook
  redraws its row then as an icon with the short label "Add AI label" (no switch, no explanation),
  which the layout took for a tool and squeezed into a slot. The row is now recognized by its
  on/off switch while the editor shows it, in any language; its label is remembered, so the
  redrawn row is never a tool and stays hidden.

- The app could start with its network error dialog instead of Facebook: any error on the page's
  own load while it was loading counted as no connection, and the dialog took the page's place,
  WebView and all. Facebook's redirect after start sometimes fails as `net::ERR_FAILED` (seen on
  GitHub's emulator, 2026-10-27, where the live checks then found no WebView). Only errors that
  mean Facebook can't be reached (no connection, a name that doesn't resolve, a refused connection,
  a timeout) show the dialog now (`isConnectionError`, `PageErrorsTest`; the live checks, which
  failed on it, are its live check).
- **No connection: Try again.** A page Facebook can't be reached for is covered by the app's own
  screen (`ConnectionErrorScreen`): what to do, a **Try again** button that loads the page again,
  and the page loads again by itself when the connection comes back (`WhenConnectionReturns`: a
  network that reaches the internet after there was none; a network that was there all along
  isn't one, so a page that fails for another reason isn't loaded over and over). The dialog it
  replaces showed only at start, had one button, OK, which closed the app, and took the WebView
  away; a page that failed later showed the browser's own error page, with nothing to load it
  again by. The page now stays underneath, with its history, so Back still works. Not shown over
  the Messages layer. Tried on the emulator (2026-11-11): started in airplane mode, the screen
  showed, and the feed loaded about 5 s after airplane mode went off. Covered by
  `ConnectionErrorTest` and `NetworkReturnTest`.
- **The no-connection screen can't crash on Android's network check** (2026-12-24, Joe's review of
  PR 377): its read of the connection at the start (`NetworkReturn.kt`, `isOnline`) was the one
  Android call left unguarded (WorkManager guards the same calls). One that throws now counts as
  online (`onlineOrAssumed`), so nothing reloads by itself and Try again still works. Covered by
  `NetworkReturnTest`; no live check, as it doesn't depend on Facebook's page.
- Battery: with **Material You** or **AMOLED Black** on, the page kept the CPU busy. On every change
  to the page (a new post, a video's timeline, a counter), `material_you.js` and `amoled_black.js`
  went over every styled element of the whole page again: in desktop Chromium, on a mock feed that
  changed ten times a second, about 300 ms (Material You) and 55 ms (AMOLED) of CPU every second, a
  phone's CPU several times that. They now look only at what changed (the elements added, with what's
  in them, and those restyled; `astryxWithin` in `scripts.js`): about 1 ms and 2 ms. Both on, with
  every other page script, went from about 330 ms a second to 15. AMOLED Black also darkens a post
  as it comes now: a box added without a style of its own was skipped until the next change to the
  page. Covered by `PageColorsJsTest`.

## CI/CD

- `./gradlew test`, `:app:lintDebug`, and `connectedAndroidTest` now gate
  every build — previously nothing ran tests or static Android checks before
  signing/releasing.
- The instrumented-tests job also launches the minified release build on its emulator
  (`.github/scripts/release-smoke-test.sh`) and fails if it crashes or isn't running 20 s later:
  the tests run unminified builds, so v1.25.1 and v1.25.2 shipped a crash at launch that only R8
  caused.
- Android lint runs as its own CI job and uploads HTML, XML, and text reports
  as a workflow artifact, including on failure. Dependency-update notices are
  advisory because the current pinned libraries target `compileSdk 36`; the
  latest available versions require the newer compile SDK.
- Split into `ci.yml` (PR validation) and `create-release.yml` (tag/dispatch
  only, calls `ci.yml` as a reusable workflow) — signing secrets no longer
  touch PR runs, and PR checks show correctly instead of "Create Release".
- AVD image + boot snapshot cached — first run populates it, later runs
  skip re-downloading the emulator/system-image and the cold boot. The cache
  key includes the installed emulator and system-image versions: a runner
  update had made the cached snapshot unusable, so every run cold-booted.
- Faster releases (about 11 min to about 7): the instrumented-test job
  compiles the app and test APKs before it starts the emulator (compiling
  next to the software-rendered emulator took most of the job), and the
  coverage report (`coverage.yml`) runs next to the release job instead of
  before it. `ci.yml` can also be run by hand on a branch (`workflow_dispatch`).
- Releases now auto-version from the merge commit's conventional-commit
  prefix (`feat:` → minor, `fix:`/`chore:`/etc → patch, `feat!:`/
  `BREAKING CHANGE` → major) instead of manual tagging.
- A push to `main` that only changes docs (Markdown, `LICENSE`, the
  `fastlane/` store listing, README images in `assets/`) no longer publishes
  a release; its commits roll into the next code release's version bump.
- Manual releases (running *Create Release* by hand with a tag, or pushing a
  `v*.*.*` tag) work again: every job was skipped because the version step
  only runs on a push to `main`, and a skipped job skips everything
  downstream of it.
- APK's actual `versionName`/`versionCode` now baked in from the resolved
  release tag at build time — previously hardcoded to a permanent `1.0.0`
  regardless of the real release version.
- Release APK filename cleaned up to `Astryxbook-<version>.apk`.
- Combined test coverage report (JaCoCo, unit + instrumented merged) added
  as a downloadable CI artifact.
- A release run that fails now says so: it opens the issue "Release run failed" (or comments on
  it while it's open) with the version, the commit, the jobs that failed and the run, and the next
  run that releases closes it (`create-release.yml`'s `report` job, `release-report.sh`). Before,
  it showed only on the Actions page: PR 176's two features sat on main unreleased until someone
  looked (2026-11-11), and step 2's release needed a rerun nobody was told about (2026-11-12).
  Found by the audit. The script was tried against a stand-in `gh` (a failed run with and without
  an open issue, a release with and without one, a run with nothing to release, a failed version
  step, a failed signing); the workflow job itself first runs on the next release.
- The instrumented tests run in six parts on six emulators, up from four (2026-11-13). The tests
  had grown to 5 to 6 minutes a part, 8.6 minutes for a pull request's checks; six parts were
  estimated at about 7. A test process that dies also takes fewer tests with it. The parts are
  split by hash, so every test got new neighbours in its process.
- A release is published only if its signature checks out (`check-release-signer.sh`): the APK
  must verify for every Android version from 8.0 on, each range signed by the expected certificate
  (SHA-256 `e4f48400…7532`, the release key). Before, a wrong `KEYSTORE_FILE` secret would have
  published an APK no installed phone could update to. The signing uses build-tools 37.0.0, named
  in the workflow instead of the newest on the runner, which a new runner image could change
  without a PR (37.0.0 had already changed `apksigner verify`'s labels: `V3.0 Signer` where 36 says
  `Signer #1`). The README now shows that certificate's SHA-256, so a downloaded APK can be
  checked (`apksigner verify --print-certs`, AppVerifier). Groundwork for the key rotation and
  post-quantum signing planned in issue 263. The
  script was tried with build-tools 37.0.0 on v1.55.4 (passes), on a copy re-signed with another
  key, on a rotated copy and on a corrupted one (each fails, naming the range); the workflow steps
  first run on the next release.
- **Releases are signed by a second, stronger key for Android 13 and later** (issue 263, phase 1).
  The release key (RSA 2048) is rotated to a new RSA 4096 key through a signed lineage
  (`signing/lineage-v31.bin`, APK Signature Scheme v3.1): Android 13+ checks the new key, and the
  lineage tells it the old one handed over, so every release still installs over the last, data and
  Facebook login kept. Android 8.0 to 12L go on checking the release key, as they can't read v3.1.
  The old key keeps its rollback right for now (a release signed by it alone still updates every
  phone, should the rotation go wrong); after a few good releases that right is revoked, and from
  then on only the new key can update phones on Android 13+. It's the classical half of the
  post-quantum signing planned for 2027 (phase 2, a hybrid ML-DSA signature on Android 17+), which
  extends the same lineage. The release job signs through `.github/scripts/sign-release.sh`, which
  `tools/rotate-signing-key.ps1` (the owner's one run: the new key, the lineage, the two GitHub
  secrets, test builds) uses too; the release check expects the new key for API 33 on, with the
  release key's v3.0 signature listed beside it. Tried with throwaway keys on the API 34 emulator:
  a rotated APK installed over a release-key one as an update (same first install time, the old
  key among its past signatures), and a release-key one installed back over it; with the rollback
  right revoked in the lineage, the release-key one was refused (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
  An APK still carrying the old lineage was taken over the revoked one, and gave the old key its
  rollback right back: the revoked lineage has to replace `signing/lineage-v31.bin`. Then with
  the real keys (the new one's SHA-256 `5f27e76c…4e7f`, also in the README), on the same
  emulator: the published v1.55.4, a local 99.99.1 signed as releases now are over it (an update in
  place, the release key its past signer, the app started), and a 99.99.2 signed by the release key
  alone over that (the rollback right, granted). First released in v1.55.5 (2026-12-08): the
  release run's check and the downloaded APK agreed, and on the owner's phone (Android 17) Obtainium
  installed it over v1.55.4 as an update (first install time kept, the new key its signer, the
  release key its past signer). The script's runs also found `tools/canary.ps1`'s way to Git's bash
  pointing at a file that isn't there when Git's `ucrt64\bin\git.exe` comes first on PATH: `$gitBash`
  is now in `tools/emulator.ps1`, found from `git --exec-path`, for both.
- **The old release key can no longer update phones on Android 13 and later** (issue 263, phase 1
  finished, 2026-12-11). After eight weeks of releases signed by both keys (v1.55.5 to v1.63.2, the
  last that granted it), the release key's rollback right is revoked in `signing/lineage-v31.bin`:
  on Android 13+ only the new key (RSA 4096) can sign an update, so a leak of the old key can't
  push one there; Android 8.0 to 12L still check the old key, as before. The owner ran
  `tools/rotate-signing-key.ps1 -RevokeRollback` (new: `apksigner lineage --set-rollback false` with
  the release key, the result checked to be the same two keys with the right gone before it replaces
  the file), which also signed the drill's builds. Tried on the API 34 emulator with the real keys: a
  local 99.99.1 signed as releases now are installed, and a 99.99.2 signed by the release key alone
  was refused over it (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`; before, it was taken). The release
  check (`check-release-signer.sh`) now fails a release whose lineage still grants the release key
  its rollback right, as one carrying the older file would give it back. Testing:
  `tools/rotate-signing-key.Tests.ps1` (the script's reading of a lineage; the release check against
  a stand-in apksigner, passing the revoked lineage and failing the older one); no live check (the
  release signing doesn't touch Facebook's page). The first release with it is checked on the owner's
  phone as an update over v1.63.2.
- 2026-12-20: **a docs-only PR skips CI's build, lint and tests, shown as skipped.** Every PR ran
  all of `ci.yml` (about 20 minutes on seven emulators), one sentence in a `.md` included.
  `paths-ignore` can't skip it: `main`'s rules require `build`, `Android Lint` and
  `instrumented-tests`, which would then never report. A first job, `changes` ("Changed files"),
  reads the PR's files (its merge commit against the base branch), and the heavy jobs run only when
  one is outside `*.md`, `docs/`, `tools/`, `.claude/` and `LICENSE`. Otherwise they show as Skipped,
  not as passed, and a skipped required check doesn't block the merge. `instrumented-tests` still
  runs, and fails, if `changes` failed. Release and by-hand runs run everything. The test parts'
  name has no matrix expression (GitHub adds each part's "part N of 6"), so skipped parts show as
  "Instrumented tests" instead of an unexpanded `${{ matrix.part }}`. The coverage report
  is no longer made for a CI run whose build was skipped. Files: `.github/workflows/ci.yml`,
  `.github/workflows/coverage.yml`. Decision: `docs/decisions/0004-skip-ci-for-docs-only-prs.md`.

## Testing

The fixed-page tests share one WebView setup, `PageFixture` (it replaced a copy in each of the 22
`*JsTest` classes), and the app-level tests and the live checks share `AppHarness`'s
`layerOpen`, `tapIn` and `tapOn` (a real tap on the element a JS expression gives; it replaced six
copies of the same "box for tapIn" script, 2026-10-28). The live checks find what's on screen with
one `shownJs(selector)` and Messenger's message box with one `MESSAGE_BOX_FIND_JS`.

A wait's failure message is written after the wait: `assertTrue({ "… ${pageShape()}" }, app.waitFor
{ … })` (`AppHarness.kt`). A plain string is built before the wait runs, so it reported the page as it
was when the wait started: 2026-11-10's daily run said the reel's address showed Home, the page the
reel was still loading over, after 30 s (issue 167). All 75 such asserts in the tests and live checks
were changed; the reel-of-a-story check also lists the main view's history, with where a redirect
took a page. No live check of its own: it changes only what a failure says.

Added test coverage for the rebrand and default-behavior changes: settings
defaults, theme colors, app identity/strings, launcher icon, applicationId,
none of which existed upstream.

Also covers the PiP focus-mode/toggle/freeze JS (`PipFocusModeJsTest`, 24
tests driven against a real `WebView` with synthetic DOM fixtures rather
than live Facebook):

- Non-kept siblings hidden at every ancestor level, not just `body`'s direct
  children; the video's own ancestor chain staying untouched.
- The download button (`download_content.js`) hidden via inline override
  in PiP and restored on exit, including the case where its own
  higher-specificity `#id.visible` stylesheet rule would otherwise win.
- The clipboard-copy button (`copy_to_clipboard.js`) hidden/restored the
  same way — same root cause, same fix, found by reading its source rather
  than live DevTools.
- Toggle targeting the locked-in video instead of re-deriving "the active
  video" by area, with both a marked-video case and a fallback case.
- The active-video freeze installed at PiP-entry: blocks writes while
  frozen, preserves whatever was already tracked at install time, resumes
  on unfreeze.
- Restore cleanup — all PiP-mode DOM markers actually removed on exit.
- The video sized to the visual viewport (wide ancestors left untouched),
  re-fitted on viewport resize, and the resize listener removing itself
  after restore; sized to the layout viewport when the visual one is as wide
  but shorter (a page kept at its full width in PiP), still to the visual one
  when it's narrower or wider (a faked `visualViewport`,
  `PageFixture.fakeVisualViewport`, which `TextWrapJsTest` shares).
- The screen pin: values held from pin time, idempotent, native getters
  restored on unpin with a single `resize` fired.
- Holding `fullscreenchange` back during PiP and replaying exactly one
  after PiP, only once resize events have settled.
- The anomaly scan (below): a clean-page case reporting nothing, and a case
  where a deliberately-unhideable element (inline `!important`, the same
  trick that caused the two button leaks) is correctly caught and named.

Lock-screen audio, fullscreen and auto-desktop have their own suites:

- `VideoCatchUpJsTest` (4, real `WebView`): `video_catch_up.js`, shared by the two below: each
  use's own clock and remembered seek time (one learning leaves the other alone), the steps (in
  step, held still ahead, faster by the gap behind, too far apart, not ready), the start
  instead of the very end, holding and releasing. Its live check is the reel comments one (it runs
  through it twice); the lock-screen use can't be checked live.
- `PipHandoffJsTest` (24, real `WebView`): the snapshot taken at page hide
  even when the video is paused right after, mute/pause and restore of the
  prior mute state, the events told to the app (the sound, its time and play
  state every second while armed, hidden, visible again only while a handoff
  is active, handback done), the seek time kept in `localStorage`, the
  stream's audio track as the sound, the handback (muted past the native
  player until in step (held still ahead, a little faster behind),
  waiting for the page to be visible, done at once for a video that can't play
  or without `video_catch_up.js`, position/play behaviour), and
  listener cleanup/re-arming. No live check: Facebook's part, the player's
  audio track, is checked by the reel comments one; the lock itself runs on
  the emulator (`MainActivityPipTest`, `-e pin`).
- `LockScreenHandoffTest` (8): handoff eligibility (`https://` only, not
  `blob:`/empty, not already paused) and parsing of the page's answer.
- `FullscreenControllerTest` (6): the show/hide contract (second show
  dismissed, hide without show is a no-op, WebView told exactly once).
- `AutoDesktopTest` (11): the effective-desktop rule, the one-time
  migration of the old persisted auto decision, and the orientation rule
  (phones portrait except fullscreen video and the Messages layer, large
  screens unlocked).
- `SettingsDefaultsTest` and `PipManifestTest` extended: lock-screen audio
  off by default; the service declared with `foregroundServiceType`
  mediaPlayback and exported.

Facebook's own player behavior (the re-pause limitation below) is
deliberately out of scope — external, unfixable from here.

App-level regression tests (with `AppHarness`) start the real `MainActivity` and drive it as a
user would, with test pages at Facebook addresses in its WebViews (no login, so they run in CI).
They catch the wiring between the activity, the effects and the scripts, which the script tests
on their own can't:

- `MainActivityPipTest`: Home with a playing video enters PiP (not with PiP off, nor after a
  pause), also while the reel buffers for a moment; focus mode
  applied and restored; the keep-playing guard only in PiP; leaving PiP keeps the page; a
  wrapper Facebook adds in PiP kept visible (the v1.32.6 black PiP); a pinch-zoomed page shown
  whole in PiP and zoomed back after; the page keeping its full-screen width in PiP, in the window's
  shape, with the video covering it, and its own width back after (`AppHarness.assertKeepsFullWidthInPip`,
  also in the live check `aReel_keepsPlayingInPip`); PiP from the Messages layer acting on the layer,
  which keeps its width too; PiP on the
  WebView that replaces a crashed renderer; lock and unlock in PiP keeping the window, the page
  and the sound; the PiP window closing when its video leaves the page, a new page loads or the app starts again
  inside it. The harness leaves PiP as the window's expand does, once the app has been told it's in
  PiP (asked while Android was still entering PiP, the window stayed in PiP for good), asking a second
  time when the first request left the window in PiP on a busy CI emulator (no live check: that's
  the test's own step, not Facebook's page).
- `MessagesLayerReelTest`: a reel shared in a chat opening in the main view, Back to the chat.
- Fixed-page tests for four page scripts that had none (2026-11-14, the audit): `HideGroupsJsTest`
  (`hide_groups.js`: the search page's last row and the groups card under a post's comments
  hidden, nothing on Home; no live check, the test account isn't shown these reliably),
  `StickyNavbarJsTest` (`sticky_navbar.js`: the top and tab bars pinned, the feed below them),
  `MessagesTabJsTest` (`messages_tab.js`: the Messages tab by its label or its icon goes to
  `/messages/` unseen by Facebook's handler, another tab doesn't) and `VideoPlayingJsTest`
  (`video_playing.js`: playing and paused told once each, a video removed while playing told
  by the poll). Their live checks: `stickyNavbar_keepsTheTabBarOnScreen_downTheFeed`,
  `theMessagesTab_opensMessagesInTheLayer`, `keepScreenOnWhileVideo_keepsItOnWhileAReelPlays`.
- `ChatBoxJsTest`: a chat's unsent message back in its box on a new page, once; a sent one (Enter
  empties the box without an input event) not; another chat's box, and a box already holding text,
  left as they are; one kept over a month dropped.
- `SendAsMessageTest`: a post's Send as a message (Facebook's Messenger share link) opening the
  Messages layer, and a chat opened there (a test page with Messenger's message box, tapped) getting
  the post's link in its box; with Messages in desktop mode off, after desktop mode is picked in the
  app's dialog (pressed by keyboard: the test's UiAutomation sees no window for the dialog); and a
  chat whose box comes 0.8 s after the tap and loses the first text put in it (as Messenger's does
  before its editor takes it over) getting the link once. A tap
  the page didn't get (a dialog Facebook's real start page pushed can take it) is made once more,
  and a failure names the taps, the dialog, the setting and the layer's address (the v1.36.2
  release run failed once without saying). Live check
  `sendAsAMessage_opensTheChatList_andTheChatPickedGetsThePostsLink`: the feed's Share sheet still
  has the item (found by its Messenger icon; the next post's Share is tried when a sheet has none;
  both tapped for real: on GitHub's Android 34 emulator a script's click opened nothing),
  still hands out a share link the app reads (its log line), and the chat list opens; with the test
  chat (`-e fbChat`, local only), the chat picked from the list gets the link in Messenger's real
  message box (a note when it takes over 2 s; about 0.4 s on the emulator), which is then emptied:
  nothing is sent.
- `aChatsUnsentMessage_isKeptOverBackAndReturn`: in the test chat (`-e fbChat`, local only), text
  typed for real into Messenger's box (never sent; emptied after) still there after Back to the chat
  list and back into the chat (Messenger's own), and after Back out of Messages and the chat opened
  again (`chat_box.js`); the keyboard doesn't come up by itself as a chat opens (`ChatBoxJsTest`).
- `ShareIntoFacebookTest`: each share target (Feed, several photos to Feed, Story, Reels,
  Groups, profile picture) taking the files in and opening its page in the right view; after Share
  to story, Facebook's stories page opening your stories (Back closes the story screen), closing
  the story screen when there's no story of yours on it, or opening the creator again for the next
  file; a story share answering the creator's text-story backgrounds empty while its files wait
  (Create story loading them); a Feed share with Home showing opening the composer from Home's box
  with a real tap, and Back from it back on Home; a feed post still uploading keeping the posting
  notification and the posting bar until it's sent, or until its page goes; a story posting going on
  out of sight with its notification (shown again by the notification, hidden again by Back) until
  it's posted, then "Your story is posted" with View opening your stories in the layer (said once,
  not again by the activity created again), and one that
  failed kept for another try; the posted-story notification opening your stories; Home reloaded
  about half a minute after a story is posted, not before; with another file to share, the
  posted-story notification showing the creator holding it rather than the stories page (no live
  check: the app's own state, and posting isn't done live).
- `AppLockTest`: off, and on without a screen lock, opening unlocked; a cold start locked and
  unlocked with the PIN; locking again on coming back; the grace period letting a quick return
  in (the PIN checks need `-e pin`, so CI, without a screen lock, skips them).
- `LinksTest`: a Facebook link opening in the app, also while it runs (the same instance) and
  when shared as text; a link to another site leaving for the browser with the page kept.
- `SaveToDownloadsTest`: a file bigger than all the memory the app may use written to Downloads
  whole (no live check of its own: the live check `aReelsDownloadButton_savesTheWholeVideoToDownloads`
  saves a real reel through the same code, the app fetching it).
- `ShareHandOverTest`: the real share bridge handing a page a video bigger than all the memory
  the app may use, whole and in pieces (it ran out of memory before); `ShareMediaJsTest` a file in
  many pieces and one the app couldn't read. No live check of their own: the live checks' shares
  (Feed, a group, Your story) go through the same hand-over.
- `MessagesLayerBackTest`: Back in the Messages layer when its page doesn't answer in time still
  going back (a step back when its history has a page, the layer closing when it has none; on CI
  the story creator the layer first opens can be in its history). Its live check is the layer's Back
  on a real chat, `backInAChat_goesToTheChatList_andThenClosesTheLayer`, which goes through the same
  `askPageForBack`.
- `PagesAndSettingsTest`: the app's scripts on Facebook's pages, Hide stories on and off, Start
  on Feeds opening the menu, Back on the first page leaving the app to the background, closing
  the app stopping its page.
  Also a page setting changed in Settings applying when Settings is closed with Back (the page
  reloaded with it), and Back with nothing changed leaving the page as it was (no live check: it
  doesn't depend on Facebook's page). And a feed ad Remove ads hides on a page in the app reaching
  the app's count once (live: the two `removeAds_` checks, when an ad comes).
- `ConnectionErrorTest`: a page that can't be reached (a refused connection), in the main view
  and in the Messages layer, covered by the Try again screen with the page kept underneath, Try
  again loading it again, and a page that loads clearing it (no live check: it doesn't depend on Facebook's page; the connection coming
  back is `NetworkReturnTest`'s, the callback itself tried by hand in airplane mode).
- `AttachFromCameraTest`: a photo request asking where from, the picker's file and the camera's
  photo reaching the page, a capture the camera gave up on and a choice dismissed leaving the next
  request working, a document request opening the picker at once (the picker and the camera app
  answered by the test). Its live check: `homesPhotoButton_asksWhereThePhotoComesFrom`, Facebook's
  own Photo button asking, dismissed.
- `AppHarnessTest`: the harness itself: a test page loaded while Android makes the activity again
  ends in the new WebView; a tap a page's script takes from every other listener is sent once. No live
  check: it doesn't depend on Facebook's page.
- `AdsPixelBlockTest`: the main view's and the Messages layer's own WebView clients answering
  Facebook's Google Ads pixel with an empty response.

`LiveFacebookCanaryTest` runs the app against today's real m.facebook.com, logged in, to catch
Facebook changing what the scripts rely on. The fixed-page tests above run each script on Facebook's
markup as it was when the test was written, so they keep passing when Facebook changes it. Every
test added or changed gets its live check here, or a reason below why it has none. A page Facebook
leaves blank on GitHub's emulator (Home, or the kept reel the reel checks fall back to) is
reloaded once, with a note, before the check fails (`awaitPage`). A check's page counts as open
only once it has replaced the app's start page (`open`, by the page's own start time), or the
Messages layer has opened: the start page is Home, so a check on Home read the start page and then
lost it as the page it asked for came (the copy-text check's "evaluateJavascript never returned",
2026-11-13). What each live check guards:
- `aReel_keepsPlayingInPip`: a reel going to PiP from Home and playing there with a visible video
  (`pip_video_detector.js`, the keep-playing guard, focus mode; `PipKeepPlayingJsTest`,
  `PipVideoDetectorJsTest`, `PipFocusModeJsTest`), still there after Facebook's measuring of the
  narrowed page (`PIP_HOLD_PAGE_WIDTH_JS`, `PipPageWidthJsTest`: without it the page drew the reel
  again with no video, 2026-12-10), the page at its full-screen width in the PiP window's shape with
  the reel covering it (`pipKeepsFullWidth`, focus mode's fit), and no PiP-narrow `vpd` cookie left once it
  ends (`MainActivity.dropPipViewportCookie`, `comingBackToTheApp_dropsTheViewportCookiePipLeft`).
- `aReelsComments_keepItsSoundPlaying_andBackPicksTheReelUpThere`: a real tap on a playing reel's
  comment button (which must still carry the icon `reel_comments_audio.js` finds it by in other
  languages, its player still listing the stream's audio track; the reel loaded whole first, as one
  watched for a while is) opening the comments with the reel's sound playing on from where the reel was, and
  Back handing it back to the reel, playing at or past the sound's position, not muted and never
  heard along with the sound; the same twice on one reel (Facebook brings it back in the same
  `<video>`); then the reel playing through its end and from its start again (a gap when a long reel
  never loads whole; `ReelCommentsAudioJsTest`). It opens the test reel at `/reel/<id>` (the test
  account's Reels tab shows "Content not found"); a Page's `/videos/` address, which the phone's Reels
  tab uses, is a path check only, in `ReelCommentsAudioJsTest`. It also reads the reel's audio track's
  index (`sidx`, more than one fragment), by which a long sound is first played from a slice; the
  slice and the takeover are in `ReelCommentsAudioJsTest` (a fake indexed track and decoder). The
  track, fetched whole for that, is fetched once more when the first fetch stalls (the 2026-11-17
  daily run: nothing in 20 s, fine run again), with a note; failed, the message says how far each
  fetch got.
- `sharingPhotosToFeed_opensTheComposerWithThemAll`, `sharingPhotosToAGroup_opensItsComposerWithThemAll`:
  three photos shared at once, each its own, all reaching Home's composer, and a group's (the public
  group the test account joined; a group's composer opened from its box, all three at once, each drawn;
  `share_media.js`, `ShareMediaJsTest`, `ShareIntoFacebookTest`). Both, and the next check, also
  check the composer as `feed_posting.js` needs it to keep a post (or a group's) going from its
  tap on Post: at `/composer/`, with one Post found by `isPostButton` (`FeedPostingJsTest`). The
  posting notification's channel (its status-bar icon, for stories too) doesn't depend on
  Facebook's page: `PostingTest`.
- `sharingAPhotoToFeed_withTheFeedShowing_opensTheComposerFromHomesBox_andBackStaysInTheApp`: with
  the feed showing, the share's composer opened by the app's tap on Home's box, never loaded
  (`HomeComposer`'s counts), with the photo in it; Back asks Facebook's "Discard post?", and the
  discarded draft goes back to Home, in the app (a composer the app had to load, Home's box hidden,
  may go straight back to Home without asking: seen 2026-11-17; `share_media.js` `composerBox`,
  `ShareMediaJsTest`, `ShareIntoFacebookTest`). It also checks that `feed_posting.js` wraps
  Facebook's WebSocket and sees the photo go up over it (`FeedPostingJsTest`); the snackbar after
  Post isn't checked, as the checks never post: it was read by hand with Only-me test posts
  (2026-11-03).
- `createStoryOnHome_opensTheStoryCreator`, `sharingAPhotoToYourStory_laysOutTheStoryEditor`: Create
  story opening the creator, and a shared photo's story editor laid out by `story_layout.js`
  (`StoryLayoutJsTest`), with the creator's text-story backgrounds requested and answered empty
  (`StoryBackgrounds`, `ShareIntoFacebookTest`).
- `twoPhotosSharedToYourStory_theFirstDiscarded_theSecondComesInTheEditor`: two photos shared to
  Your story, the creator taking the first alone; after Discard and Facebook's "Discard story?", the
  second in the editor, laid out (`share_media.js` `shareToStory`, `ShareMediaJsTest`). The next
  story after one posted can't be checked live without posting: it was tried on the emulator with a
  test story (2026-11-09; `ShareIntoFacebookTest`).
- `theStoryEditorsShare_saysWhenItsBusy_asStoryPostingReadsIt`: the real Share to story in
  `story_layout.js`'s bottom row carrying `aria-busy` (`"false"`, never pressed), which
  `story_posting.js` reads (`StoryPostingJsTest`). Its `"true"` while posting and the failure that
  follows can't be checked live without posting: they were read on the emulator with every request
  held (2026-11-02).
- `theStoryEditorsMusicList_isClosedByATapOnDiscard`: the real music list opened by a real tap on
  Add music, seen as an open panel with the keyboard down, and a tap on Discard closing it through
  its close button without going through (tried on Discard, never Share; `StoryLayoutJsTest`). The
  music muted while a story posts can't be checked live without posting (`StoryPostingJsTest`); its
  `<audio>` element was read on the emulator with a song picked (2026-11-17). A tap that opens no
  list within 15 s is made once more, with no dialog on the screen, and noted
  (`story-music-second-tap`) with what the first one hit (docs/decisions/0010): it failed there on
  2026-12-02, 12-16 and 12-23 (issue 366), and passed 5 of 5 on the same build right after. The
  cause isn't known.
- `aStoryFromTheShareScreen_withItsText_findsFacebooksShareToStory`,
  `aPhotoPostedFromTheShareScreen_hasItsTextTyped_andFindsFacebooksPost`: a picture shared to Your
  story (a text drawn on it) or Feed (with the post's text), Share pressed on the app's share
  screen: on the real creator `share_media.js` finds Share to story ready with the story in the
  editor, and in the real composer the text typed into Facebook's box and Post found, never pressed
  (`ShareMediaQueue.noPress`, checked in the page's script first; `ShareMediaJsTest`,
  `ShareIntoFacebookTest`). The press itself and the app going back once posting can't be checked
  live without posting: the feed's was tried on the emulator with an Only-me test post, deleted
  right after (2026-11-17). The share screen itself doesn't depend on Facebook's page
  (`ShareIntoFacebookTest`, `StoryTextRenderTest`). The other Story and Feed live checks go through
  its Edit in Facebook.
- `facebooksStoriesPage_afterAStory_showsYourStoriesOrClosesTheStoryScreen`: Facebook's stories page
  still at `www.facebook.com/stories`, with the Add to story link `open_own_story.js` finds your
  card by; on the real page the account's own stories open (full screen, Back closes the story
  screen) or, with none, the story screen closes (`OpenOwnStoryJsTest`, `LayerStoryViewerJsTest`,
  `ShareIntoFacebookTest`). With the day's story (below) the account has one, and it must open;
  without `-e postStory true` (GitHub, a run by hand) it has none, and that case is untestable.
  That Facebook goes there after Share to story isn't checked here: only a real post gets there.
- `aPostedStorysNotification_opensYourStoriesInTheLayer`: a tap on "Your story is posted" loading
  Facebook's real stories page in the layer (`OWN_STORY_URL`), still at `www.facebook.com/stories`
  with the Add to story link `open_own_story.js` finds your card by (`ShareIntoFacebookTest`). The
  day's story must then open there (`open_own_story.js` marks `__astryxSharedStoryOpen`); without
  `-e postStory true`, untestable. The posting bar and Home's reload don't depend on Facebook's page
  (`PostingTest`, `ShareIntoFacebookTest`).
- The day's story (`postTheDaysStory`, with `-e postStory true`, which `tools/canary.ps1` passes, the
  daily run's and a by-hand run alike; since 2026-12-15): stories last 24 hours, so the two own-story checks
  above need a new one every day. The first of them to run shares a 720x1280 picture to Your story
  and presses the native share screen's Share, so the app posts it itself (`share_media.js` presses
  Share to story, `story_posting.js` and `Posting` see it posted, `Posting.lastPosted`): the auto
  share checked end to end, against the real page, where the other story checks stop before Share.
  Its audience is the account's story privacy, Friends; the account's one friend is the owner's own
  account (since 2026-12-15; before then it had none), so only the owner sees the story besides it.
  The only thing the checks post, and once a run: shared once even when it isn't seen posted (one not
  seen within 3 minutes, the PC in standby, had posted all the same, and the second own-story check
  shared another, 2026-12-16); that check then fails at once. Once posted, the check forgets it (`Posting.lastPosted`, as a new
  process would): the app reloads Home for its stories row for up to 15 minutes after a story, and
  under the next checks that took the group share away from its group (twice on 2026-12-15). The
  notification check takes the story already open as well as the Add to story link (the viewer hides
  the link, and `open_own_story.js` can open the story before the check looks).
- The reel checks' reel: the test account's Reels tab says "Content not found" (still so after it
  posted a reel of its own), so `openPlayingReel` opens the account's kept reel instead
  (`KEPT_REEL_URL`: a 45 s test video with a tone, caption "Astryxbook reel check, kept, only me",
  audience Only me, posted 2026-12-15 with the user's OK, never deleted). It has to be long: the
  comments check moves the reel to 5 s and wants 12 s left (a 6 s one, posted first, looped and
  failed it, and was deleted). A stranger's public reel stood in until then, which its owner could
  have taken down under every reel check.
- `removeAds_hidesTheFeedsAds`, `removeAds_emptiesTheReelsAds`: `adblock.js` (`ReelAdsJsTest`,
  `FeedPostJsTest`). An ad label it missed, found by its text, fails the check; a run that saw no
  ad says so as untestable (it reported a gap, `feed-ads`, `reel-ads`, until 2026-11-25: the test
  account is never shown ads, and issue 159 warned of it for weeks with nothing to do; the phone's
  Ads removed count is the real-world check); ads it did hide must have reached the app's count
  (`AdsHidden`). The reels check moves on by a real swipe up (`AppHarness.swipeUp`), up to 15
  reels: until 2026-12-16 a script's `scrollIntoView` of the next reel never left the first, so
  every run had looked at only the 4 or 5 reels Facebook draws at first (25 swipes that day went
  through 25 reels, no ad among them). The feed check counts posts through `scripts.js` `feedPostRows` and fails
  when it finds none: it used to only note that (the test account has no friends, but its feed has
  group and suggested posts), which hid Home dropping the cards `adblock.js` looked for.
- `aReelsPlayer_hasItsMp4InDataVideoUrl`: the reel player's `data-video-url` being an MP4 the page
  can fetch (downloads and the lock-screen audio hand-off; `MediaDownloadJsTest`,
  `FileDownloadJsTest`, `PipHandoffJsTest`).
- `aReel_showsNoOpenAppButton`: Reels' "Open app" button, found by its label, hidden by `scripts.js`
  (`ReelsBarJsTest`).
- `theFeed_showsNoGetTheAppSheet`: the "Facebook is better on the app" sheet pressed away
  (`AppPromptJsTest`). It shows only now and then, so most runs pass without seeing it. The
  re-presses, the shape logged and the sheet over Reels have no live check of their own: none can
  bring the sheet up (it didn't come back when tried on the phone, 2026-12-16), and the
  test account has never been shown it over Reels.
- `theFeed_hasItsAdsPixelBlocked`: the feed's Google Ads pixel frames answered empty by
  `RequestBlockingClient` (`AdsPixelBlockTest`; the client counts what it blocked, `adsPixelBlocks`).
- `aPhotosDesktopPage_namesThePostItsTilesShow`: the desktop photo page naming its post, which
  memory photos open (`PhotoPost.kt`, `memory_photos.js`, `MemoryPhotosJsTest`), checked on a
  public NASA post with three photos since memories are rare.
- `theFeed_isLaidOutAsTextWrapExpects`: feed text still `white-space: pre` in boxes of a fixed
  inline height, as `text_wrap.js` needs (`TextWrapJsTest`).
- `holdingAPostsText_copiesIt_butNotItsName`: a real long press on a feed post's body copying its
  text (read from the clipboard), then one on the post's name copying nothing; the body found by
  `copy_post_text.js`'s own `isPostBody` (a post's first text as wide as the post, before its
  photos), so Facebook moving its posts' text fails it (`CopyPostTextJsTest`). The name is held
  last: a Page's name held opens Facebook's own card of the Page over the lower half of the screen,
  where a hold after it landed (2026-11-13). Home is scrolled while no body shows (it once drew only
  its top). A post cut short at its "See more" button is held first where the feed has one, and its
  copy must not end with the button's label (a `copy-see-more` gap when none is). The first hold is
  the page's first long press: the one the selectable button took (2026-11-27 to 12-10, a note every
  run). The comment menu winning over it and "See more" opened first were tried on the
  emulator by hand (2026-11-10).
- `pageZoom_laysTheFeedOutForTheZoomedWidth`: Page zoom at 130% giving the zoomed viewport, a `vpd`
  cookie with the zoomed width and a feed laid out to fit it (`page_zoom.js`, `PageZoomJsTest`). A
  PiP-narrow host-only `vpd` beside it is noted.
- `theFeed_keepsTheDeviceInfoKeyTheRelayoutClears`: `sharedprefs.web.last_device_info` in
  `sessionStorage`, which the re-layout after an empty PiP window removes.
- `startOnFeeds_pressesTheMenusFeedsEntry`, `facebookNotifications_readTheCountsFromTheTabBar`:
  `open_feeds.js` (`OpenFeedsJsTest`) and the notification counts (`FacebookCountsNotificationTest`).
- `backToAReelLoadedAgain_thenBack_endsOnThePageBeforeIt`: Home, the kept reel and Notifications
  opened by the app, then Back twice ends on Home (`BackHistory`, `BackHistoryTest`). The reel
  counts once the main view is at its address, not on any video (Home's feed has them: on
  2026-12-18 the reel's load left the main view on Home, which failed as Back). A reel load
  Facebook sent to its app (`intent://`) is noted. The test account's reel didn't bounce when it
  was written, so until it does the check only guards Back over a reel loaded again; the bounce
  itself was tried on the emulator with DevTools' `Fetch` answering the reel's load with
  Facebook's redirect.
- `hideStoriesSuggestedPeopleAndReels_hideWhatTheFeedShows`: with the four Hide settings on, down
  15 screens of the feed nothing they hide shows: Create story (`hide_stories.js`), a suggested post's
  Follow / Join (`hide_suggested.js`), "People you may know" (`hide_pymk.js`) and a Reels box
  (`hide_reels.js`), each found by what the user sees rather than the scripts' selectors, and
  counted as shown while any row of its post shows (`feedPostRows`). The test account's feed had no
  People you may know or Reels box when it was written: those are noted when absent. Covered by
  `FeedPostJsTest` (the post as rows and as a card).
- `theFeed_asksForMorePostsBeforeItsLoadingRowShows`: with Hide suggested posts on, the feed list
  still has its loading row (else it fails: `feed_prefetch.js` would have nothing to watch), and
  the app passes it on to Facebook while it's still below the window (`window.__astryxFeedPrefetched`'s
  `farthest`; `FeedPrefetchJsTest`). It read the last pass's distance until 2026-11-04, when the
  daily check failed on a pass made on screen after the first had gone out early: Facebook can
  watch the row again once it's on screen, after an ask that brought nothing. A first batch
  shorter than the screen (its loading row on screen from the start) leaves no early to check: a
  gap (`feed-prefetch`), not a failure. On 2026-11-14 the check failed 4 of 7 runs with "at most
  -466 px below the window", main's build too, then passed 12 of 12; the failure now also shows
  the feed as it was at the start, to tell that case from a script that stopped asking early.
  That the next posts then arrive is checked when they come: the test account's feed stopped after
  one batch until it followed NASA, National Geographic and BBC News (2026-10-30); on 2026-12-16 it
  went through about 70 posts in several batches, so a run without a second batch is a gap
  (`feed-second-batch`; untestable until then). Asking again when an early
  ask brings nothing has no live check: it waits for Facebook to drop an ask, which no run can
  bring about.
- `backOnTheFeed_scrollsToTheTop_thenLeavesTheApp`: `scripts.js` `isFeed()` still recognising the
  feed, and Back on it scrolling to the top, then sending the app to the background
  (`BackHandlerJsTest`).
- `stickyNavbar_keepsTheTabBarOnScreen_downTheFeed`: at the feed's top, the tab bar right under the
  header's logo row and the feed's first row right under the tab bar; the tab bar still on screen
  three screens down (`sticky_navbar.js`; on by default).
- `theMessagesTab_opensMessagesInTheLayer`: a real tap on the Messages tab (its "messages, …" label,
  which `messages_tab.js` finds it by) opening Messages in the layer.
- `keepScreenOnWhileVideo_keepsItOnWhileAReelPlays`: Keep screen on (while a video plays) keeping
  the screen on for a playing reel and letting it go once paused (`video_playing.js`; the unit test
  `KeepScreenOnTest`). It pauses the reel once it has played 3 s: paused by a script in its first
  seconds, Facebook's own player plays it again (its `play()`, 0.8 s on; the check failed 3 times in
  4 on 2026-12-09, issue 277), where a reel paused later stays paused.
- `aPageOpenedAsALink_showsInTheApp`: a public Page opened as a link showing in the app; a load
  Facebook sent to its app (`intent://`, `intentFallbackUrl`) is noted.
- `aPagesNewestPost_opensFromItsTime`: a public Page's newest post found by its time, as
  `open_new_post.js` finds it on the user's profile, and a click on it opening the post. The
  composer's "Posted" snackbar it waits for isn't checked live: the checks never post (it was read
  on the emulator with Only-me test posts, deleted after, 2026-10-30).
- `aLinkInAPost_opensItsSiteOutsideTheApp`: a real tap on a web link in a public Page's post (NASA's)
  opening the site outside the app, not a Facebook redirect (Facebook navigates straight to the site
  with an `fbclid` now; `fbRedirectSanitizer` unwraps the older `l.facebook.com/l.php` links). The
  browser's launch is caught by an `ActivityMonitor`, so nothing opens. No link in the Page's latest
  posts is a gap (`post-web-link`).
- `pinchToZoomOff_keepsTheFeedUnzoomed_butPhotosStillZoom`: a real pinch (`AppHarness.pinch`) leaving
  the feed at 1x and zooming a photo page (`pinch_to_zoom.js`). Facebook adds a second, zoomable
  viewport `<meta>` of its own (seen 2026-10-30), which is why the zoom itself is checked.
- `aPhotoPage_showsTheDownloadAndCopyButtons`: `download_content.js`'s Download button and
  `copy_to_clipboard.js`'s Copy button over a public photo (`media_viewer.js`, `MediaDownloadJsTest`).
- `desktopLayout_showsTheDesktopFeed_andOffAgainTheMobileOne`: Desktop layout showing the desktop
  feed (`isDesktopMode`, `isFeed`), and the mobile feed again once it's off (`mobileSiteUrl`).
- In a chat named by `-e fbChat` (the chat's address, `e2ee/t/<id>` or a bare id; skipped without
  it), one with a photo and a shared reel. These run only on the local emulator
  (`tools/canary.ps1 -Chat`): the test account's chat is end-to-end encrypted, and GitHub's emulator,
  logged in by cookies alone, gets its restore prompt instead of its messages:
  `aPhotoInAChat_fillsTheLayersViewer_andBackClosesIt` (`layer_photo_viewer.js`,
  `LayerPhotoViewerJsTest`; it opens the largest picture that isn't a link's, since a link preview
  the Send as a message test left at the chat's end was opened instead), `aReelSharedInAChat_opensInTheMainView_andBackGoesBackToTheChat`
  (`MessagesLayerReelTest`; the main view also leaves the reel),
  `aPostSharedInAChat_opensInTheMainView_andBackShowsTheChatAtIt` (`messagesLayerExit`; the post
  scrolled to the top, `linked_post.js`),
  `aPostThenAReelFromAChat_backEndsOnTheFeed_withNothingLeftBehind` (a post, then a reel, then Back
  out of Messages: the main view ends on the feed with neither left in its history) and
  `backInAChat_goesToTheChatList_andThenClosesTheLayer` (`messages_layer_nav.js`,
  `MessagesLayerBackJsTest`).

Not checked live: the `intent://` fallback for a full profile load (Facebook didn't redirect the
test account's loads on 2026-10-24 or its reel loads on 2026-10-30, so there was nothing to check), the PiP window's own behaviour
(`PipVisibilityJsTest`, `PipVideoGoneJsTest`: the reel check covers PiP on the mobile site, not the
desktop player's), pinch-zooming a chat photo (`MessagesLayerZoomTest`: a test WebView can't
pinch) and a story opened from a chat (`LayerStoryViewerJsTest`: the test account's story tray is
empty, and the checks never post one). AMOLED black and Material You (`amoled_black.js`,
`material_you.js`, `PageColorsJsTest`) aren't checked live either: they recolour Facebook's dark and blue styles, and
Facebook picks its dark theme on its server (the emulator's dark mode left the test account's
pages light, 2026-10-30). `hide_groups.js` (group suggestions on search and under posts) and
`copy_to_clipboard.js` (the desktop viewers) have no live check yet. The check needs a logged-in device, so it runs only with `-e canary true`; the CI checks skip it. The daily
**Daily Facebook check** workflow (`facebook-canary.yml`) runs it on GitHub's emulator, logged in
to a Facebook test account through its session cookies (the `FB_TEST_COOKIES` secret), and opens
a "Daily Facebook check failed" issue when a check fails (closed by the next passing run). When
Facebook has ended that session, the checks fail with "Facebook session expired" (found by the
login cookie, and by the logged-out page's title, since its Home asks to log in without a password
box), and the secret needs fresh cookies: `tools/renew-fb-cookies.ps1` takes them from the debug
app's login on the local emulator (log in to the test account there first), sets the secret without
showing them, and starts the checks once (`force`). Facebook ended the session after 7 days, then
after 3.5 (2026-10-27, 2026-10-31), each time the night after a day of 10+ runs (branches checked
by hand): every run is a new emulator on a new IP replaying the same cookies. So the workflow runs
the checks at most twice a UTC day, any branch, by hand or not (`MAX_A_DAY`; a run past that
stands down with a notice), and branches are checked on the local emulator. GitHub
drops many scheduled runs, so it's scheduled every 2 hours from 05:37 to 17:37 UTC and the later
runs stand down once one has run. The workflow keeps the emulator's screen on, and each check wakes it: with the
screen off the app makes no WebView (it's made during layout), and checks failed with "webViews=0";
a failure's app state says whether the screen was awake. The reel check presses Home only once the reel plays on as the app's PiP detector
counts playing: unmuted, a reel buffers for a moment on GitHub's emulator. When the app's last PiP
params had auto-enter off before Home anyway (a stall longer than the detector's 2 s grace), the
check plays it again and presses Home once more, and says so: a "Live check note" warning on the
run (and in the failure issue when the run fails), from a `CANARY NOTE:` line in the test's output. `tools/canary.ps1` runs it on a local emulator that is logged in. Nothing is posted: the checks
stop at the open editors.

A green run says that nothing the checks could see broke, not that every part was checked. Since
2026-10-30 the checks tell three cases apart:
- **Failure**: the page no longer looks as the app expects, including when a check finds nothing
  of what it checks (no feed posts, no Add music tool). Until then several such cases were only
  noted, and the feed check noted "no feed posts" on every run from its first one (2026-10-24)
  while Remove ads hid nothing on Home.
- **Gap** (`gap(key, …)`, a `CANARY GAP: [key]` line, a "Live check gap" warning): Facebook gave a
  check nothing to check this run, though it usually does: no suggested post (`suggested-posts`),
  no second batch of feed posts (`feed-second-batch`), no web link in the Page's posts
  (`post-web-link`), no Open app button (`open-app-button`), no ads pixel (`ads-pixel`), no
  server-broken text (`text-wrap-breaks`), the stories page loaded wide (`stories-width`). Each run
  keeps its gaps (artifact `canary-gaps`, 30 days); a key in this run and the 6 runs of the checks
  before it opens the "Daily Facebook check: parts unchecked for 7 runs" issue, rewritten (not
  commented on) while it lasts and closed by a run where they were all checked again.
- **Note** (`note(key, …)`, a "Live check note" warning): a check that passed after a workaround (a
  reload, a second Home, an `intent://` fallback, a PiP `vpd` cookie removed). In the PC's daily
  check, a key in this run and the 2 before it opens the "Daily Facebook check: workarounds needed 3
  runs in a row" issue, rewritten while it lasts and closed by a run without it: the copy check
  needed its second hold every run from 2026-11-27 to 12-10, a note each day, while holding a post
  copied nothing the first time for everyone.
- **Untestable** (`untestable(…)`, a `CANARY UNTESTABLE:` line in the run's output, no warning): a
  part no run can check, the same every day: ads on the feed and in the reels, People you may know
  and reels boxes on the feed, a tab bar above a reel (Facebook shows none of them to the test
  account: on 2026-12-16 no ad in about 70 posts and 25 reels, its People you may know only on the
  Friends tab, no Video tab, and m.facebook.com's settings have no tab bar choice), a story of its
  own (without `-e postStory`), the chat checks on GitHub (no `fbChat`). Covered
  by fixed-page tests only. They were warnings at
  first, repeated on every run, and buried the ones that said something about that run.
- Tests without a live check of their own (they don't depend on Facebook's page): the replayed
  share and link (`IncomingIntentsTest`, `ShareIntoFacebookTest`, `LinksTest`: Android's intents),
  the settings file's choices (`SettingsBackupTest`) and the redirect rule (`FacebookFetchTest`: a
  local server). The fetches themselves stay covered live by
  `facebookNotifications_readTheCountsFromTheTabBar` and
  `aPhotosDesktopPage_namesThePostItsTilesShow`, which now go through `openFacebookPage`.
- CI failed the camera and connection tests now and then, and twice in a row on the release run of
  PR 176 (Try again, camera), never on a local emulator: CI's emulator showed Android's "Pixel Launcher
  isn't responding" dialog over the app, which took the tests' taps. The harness presses Wait on it
  before every tap and screen read (`AppHarness.dismissNotResponding`), then waits for the app's
  window to have the focus again. Raised locally by freezing the launcher: the camera test failed
  as on CI before, passes after. The app now logs a page's load error (its code), the Try again
  screen showing and each file request (`Astryxbook`), and the camera test's failures name the
  touches the page got and the focused windows.

## Messages in desktop mode

Facebook's mobile site (`m.facebook.com`) no longer has Messages: its Messages tab sends
you to the Messenger app, then to an "Open Messenger" page whose button leads to Google
Play. When the setting is on, Messages opens inside the app instead, on the desktop
site, in its own layer over the page you were on. Contributed by Ufoex (PR 6); the
separate layer was added on top.

- **Messages layer** (`MessagesLayer.kt`): a second WebView with the desktop user agent,
  drawn over the main one. The main view keeps its mobile page and scroll position
  underneath, and its videos are paused while the layer is open. Back steps through the
  layer's own history (a reel back to the chat, a conversation back to the chat list),
  then closes the layer and you're back exactly where you were in the feed. The layer's
  WebView is destroyed when it closes.
- Every Messages/Messenger entry point (the Messages tab, `facebook.com/messages`,
  `m.me`, `messenger.com`, `fb-messenger://`, `intent://`) opens the layer. Links that
  point at a conversation keep it (`/messages/t/<id>`, `m.me/<name>`,
  `messenger.com/t/<id>`, `fb-messenger://user/<id>`); anything else opens the inbox.
- **Send as a message** in a post's Share sheet works: m.facebook.com hands the post to the
  Messenger app (`intent://share/?link=<the post>…;package=com.facebook.orca`), which the app
  never launches, so the tap did nothing (desktop mode off: "not supported"; on: the inbox opened
  without the post). Since v1.36.3 the Messages layer opens the chat list, with a banner over it
  ("Open a chat to send the post", and a close button that drops the post); the chat the user
  opens gets the post's link in its message box (`put_link_in_chat.js`, Messenger's own preview
  card follows), and the user sends it. Since v1.36.4 the link is there some 0.4 s after the chat
  is tapped (it was about 4 s, measured on the emulator): the script watches the page and puts the
  link in as the box appears, trying again 0.2 s on (an insert made as the box appears is lost
  before Messenger's editor takes the box over), instead of the app asking every 0.7 s and waiting
  1 s between tries. v1.36.2 opened the desktop site's Send in Messenger dialog
  (`www.facebook.com/share_as_message/?link=…`) instead: in an end-to-end encrypted chat its Send
  posted an attachment the chat showed as an empty message, and the other side got nothing (seen on
  a Galaxy A56 and the emulator, 2026-10-28). With Messages in desktop mode off, the app's "Read
  your messages here?" dialog offers desktop mode (or the Messenger app, by its own
  `fb-messenger://share/?link=…` link) first. `messengerShareLink` in `MessagesDesktop.kt`,
  `MessagesLayerState.linkToSend`; covered by `MessagesDesktopTest`, `MessagesLayerStateTest` and
  `SendAsMessageTest`. The sheet's other items (Share to
  Facebook, a friend's profile, a group, Copy link, Share via…) were checked on the emulator
  (2026-10-27) and need nothing from the app beyond what it already does.
- **A message typed and not sent stays in its chat**: Messenger keeps what's typed in a chat's box
  only while its page lives. Back to the chat list and into the chat again kept it, but Back on the
  chat list closes the layer, and the chat opened again had an empty box (the user's report,
  2026-11-10; reproduced on the emulator). `chat_box.js` (a layer page script) keeps each chat's
  unsent text in the layer's storage (0.3 s after a change, a key or a click, so Enter and Send,
  which empty the box without an input event, drop it) and puts it back as that chat's box next
  shows empty, for 30 days. The layer's WebView takes the focus as each page loads, as a tap would:
  the browser's insertText goes only into a focused page (the keyboard doesn't come up by it).
  `put_link_in_chat.js` now finds and types into the box through `chat_box.js`. Covered by
  `ChatBoxJsTest` and `SendAsMessageTest`.
- Facebook pages opened from a chat (a profile; posts since v1.35.17 open like reels) open in the layer too, on the desktop
  site, which opens profiles without pushing the Facebook app; Back returns to the chat.
  Handing them to the mobile view instead lost the feed position and broke on Facebook's mobile
  redirects (profiles redirected to the Facebook app). Routing is in `messagesLayerRoute`;
  non-Facebook links go to the system as in the main view.
- A photo opened from a chat fills the screen's width, with rounded corners, as in the Facebook
  app: the desktop viewer put it in a middle column between two columns for its arrows, about
  half the width at phone size. The arrows are laid over the photo instead
  (`layer_photo_viewer.js`, Messages layer only, not the creators). Back with a photo open
  closes the photo (Escape, as the viewer's own key), instead of stepping the layer back a page,
  which left the chat for "No chats selected". Covered by `LayerPhotoViewerJsTest` and
  `MessagesLayerReelTest`.
- A story opened from a chat (a reply or reaction to a story) fills the screen, as in the
  Facebook app: the desktop stories viewer kept its 360 px Stories column (Your story, All
  stories) beside the story, which pushed the story off the right edge at phone width, and
  Facebook's top bar covered the story's own header. At phone width both are hidden while a
  story is open (`layer_story_viewer.js`, Messages layer only); Back leaves the story for the
  chat. Covered by `LayerStoryViewerJsTest`.
- A photo sent in a chat can be pinch-zoomed: the desktop photo viewer shows it small at phone
  width and has no zoom of its own for fingers, and the layer's WebView had pinch zoom off (and
  *Pinch to zoom* off locked it too; the lock now leaves the layer alone, as it leaves the mobile
  site's photo pages). Not in the story and reel creators, whose editors follow finger drags.
  Covered by `MessagesLayerZoomTest`.
- A reel shared in a chat opens in the main view's mobile reel player
  (`m.facebook.com/reel/<id>`): on the desktop reel page in the layer it was drawn small in the
  phone-wide layout, couldn't be enlarged, and played without sound even when unmuted (seen on a
  Galaxy A56). Back on the reel reopens the chat it came from. Facebook's share link for a reel
  (`/share/r/…`) still opens in the layer first and leaves once it reaches the reel's page. The
  chat stays on screen until the reel has loaded (closing the layer at once showed the feed for a
  second), and only a chat counts as the page to go back to: the share link did, so Back opened
  it again, and the reel, on every press. The chat's layer is then kept, out of sight, behind the
  reel (stepped back to the chat in its own history), so Back shows the same chat where it was:
  opened anew at its address, an end-to-end encrypted chat landed on the chat list. While it's out
  of sight it paints nothing and sits under the main view (it painted its page colour over the
  reel: a black screen in dark mode). While the chat is on screen, the main view's videos stay paused:
  Facebook's reel player started the reel again under the chat, with its sound.
- Back in the Messages layer goes as the desktop site does at phone width: a photo closes, a chat
  goes back to the chat list (the chat header's own Back button, the one with the chat's name next
  to it: not the list's search icon), the chat list closes the layer,
  and other pages (a profile opened from a chat) step back a page. Stepping back a page from a
  chat left "No chats selected".
  Covered by `MessagesDesktopTest` and `MessagesLayerReelTest`.
  In an end-to-end encrypted chat the name can be a plain heading rather than a link: Back then
  closed the whole layer (found by the live checks on the test account's chat with itself). A
  heading next to the button now counts while the chat's message box is on screen.
  Covered by `MessagesLayerBackJsTest`.
- **Reels and posts opened from a chat no longer pile up.** Back on a reel a chat opened showed the
  chat again but left the reel in the main view under it: once Messages closed, the main view
  showed that reel as if it were the feed, and each Back went through every reel opened from the
  chat. The main view now goes back to where it was before the reel (the page loaded anew when the
  reel took its place in the main view's history), and a page it loads under the chat is kept
  paused like the rest. Seen on the phone, with v1.35.14.
- **A post shared in a chat opens like a reel**: in the main view, on the mobile site (which shows
  it as Home with the post at the top, at Home's address), with the chat kept out of sight behind
  it, so Back shows the same chat at the same place (`messagesLayerExit`: its `/share/p/` link,
  `/<page>/posts/<id>`, `permalink.php`, `story.php`). Opened in the layer, Back first landed on
  the chat list (v1.35.15 tapped the chat's row again), then on the chat's latest messages with a
  visible jump back to the post (v1.35.16 scrolled to it). Since the post's address is Home's, Back
  counts the main view one step past where it was as the post. Other pages opened from a chat (a
  profile) still open in the layer; for those the chat is kept as the page goes (`sessionStorage`)
  and comes back at the link that was tapped. Since v1.35.18 the post is also scrolled into view:
  Home showed it as a "From your link" card under the feed's first post, further down the page;
  `linked_post.js` finds that card by its shape (a feed card whose first row is a short text label
  without a picture, in any language) and scrolls it to the top, under the bars, unless the user
  has touched the page (`LinkedPostJsTest`).
- **A reel whose share link comes back as a story opens its reel page.** For a reel posted as a
  video in a post, Facebook answered its `/share/r/` link with an app link whose web fallback is
  the story's address (`story.php?story_fbid=<the reel's id>&share_url=<the /share/r/ link>`), so
  it opened as a post on Home while another reel in the same chat opened its reel page (seen on a
  Galaxy A56 with v1.35.17, recorded over DevTools). `messagesLayerExit` sends such a story, one
  whose `share_url` is a reel's share link, to `m.facebook.com/reel/<story_fbid>/` (`reelOf`; `MessagesDesktopTest`,
  with the address the phone got). The test account's reel links go to `/reel/<id>` directly, so
  the live check `aReelThatComesBackAsAStory_opensItsReelPage` follows such a story address inside
  Messages (its inbox, no chat needed) and checks the reel's page opens and plays.
- **A video shared in a chat opens in the reel player too.** Its "Click to see post" opened the
  desktop Watch page in the layer, laid out phone-wide: the "Video" heading stood a letter a line
  and the video was pushed half off the screen (seen on a Galaxy A56, 2026-11-26). A video's
  address (`/watch/?v=<id>`, `/video.php?v=<id>`, `/<page>/videos/[<title>/]<id>`) now leaves like a
  reel's, for `m.facebook.com/reel/<id>/`, with the chat kept behind it: the mobile site opens any
  video's address there itself, a wide 16:9 one too (tried on the emulator). Facebook's `/share/v/`
  link still opens in the layer first and leaves once it reaches one of those (`MessagesDesktopTest`;
  live check `aVideoFollowedInMessages_opensItsReelPage`, a wide NASA video's Watch address followed
  inside Messages).
- **Back no longer replays a reel once Messages closes**: when the reel had taken the earlier
  page's place in the main view's history (a reel loaded before that page was kept), the main view
  loads that page again under the chat, and the reel used to stay behind it, so Back after
  Messages closed showed the reel again; it leaves the history once the page has loaded. Reported
  on the phone with v1.35.16 (a post, then a reel, from the same chat). Covered by
  `MessagesLayerStateTest`, `MessagesDesktopTest`, `MessagesLayerReelTest` and
  `MessagesLayerBackJsTest`, and live by the chat checks, which now also run the phone's whole
  sequence.
- **Leaving Messages for Facebook's own sections** closes the layer: Home (or the logo)
  returns to the main feed where you left it, and Friends, Groups, Watch, Marketplace, the
  Reels tab and the like open their mobile page in the main view
  (`messagesLayerExit`). Before, they stayed in the layer: its desktop feed looked like
  the main one, so reels picked from there played in the desktop layout and its gear did
  nothing. The desktop site often changes pages in-page rather than loading them, so
  `messages_layer_nav.js` reports those URL changes (`LayerBridge`) as well. Pages a chat
  links to (a video, a group, a profile) still stay in the layer; reels and posts leave for the main view.
- The gear the page scripts add to the desktop header opens the app's Settings from the
  layer too (it had no `SettingsBridge`).
- The layer gets the same page scripts as the main view (download hook, theme and so on).
- **PiP:** videos in the layer (a shared reel, a video in a chat) go to Picture-in-Picture
  like feed videos: the layer gets the same detector (`pip_video_detector.js`, `PipBridge`),
  and while it's open every PiP action (focus mode, the Play/Pause button, lock-screen
  audio, the fullscreen hand-off) acts on the layer's page instead of the feed's
  (`PipTarget`). Closing the layer reports "no video playing", so leaving the app
  afterwards doesn't start PiP. The PiP scripts themselves are unchanged.
- **Landscape:** while the layer is open, phones follow the system auto-rotate setting, so
  the desktop Messages page can use the full width (chat list beside the conversation,
  all composer buttons). Closing the layer returns to portrait. The page underneath
  reflows when the screen turns, so its scroll position is saved when the layer opens and
  put back after the rotation back. Leaving a fullscreen video inside the layer keeps it
  rotatable.
- `messages_tab.js` hooks the Messages tab so it opens the layer directly. It's injected
  on every page load while the setting is on (bundled copy, like the PiP detector), so
  it works right after the setting is switched on, not only after "Apply immediately?" or
  a restart; otherwise Facebook left its "Get the Messenger app" page on the feed under
  the layer. It recognises the tab by its English label or its icon glyph. There is no position check on purpose:
  if Facebook changed both, matching by position could hijack another tab, and a miss
  still ends in the layer through the tab's intercepted `fb-messenger://threads` link.
- Setting **Messages in desktop mode** (off by default, opt-in). Off keeps the previous
  behavior, including `fb-messenger://` links reaching the Messenger app.
  Not used when the whole app is already on the desktop site (Desktop layout, large
  screens), which shows Messages by itself; there, web Messages links (`m.me`,
  `messenger.com`, mobile `/messages`) now open as the desktop Messages page in the app
  instead of the browser.
- `MessagesDesktopTest` covers the URL helpers and the layer's routing.

## Messenger calls

- **Voice and video calls** in the Messages layer (Messages in desktop mode): the call
  opens in the layer, and the first call asks Android for the camera and microphone. Only
  Facebook's and Messenger's own `https` pages get them, and only those two (other requests,
  such as protected media IDs or MIDI, are still denied); compose-webview's own handler
  would have granted them to any page once the app held the permissions, so the app
  replaces it. The camera and microphone aren't required hardware, so the app still
  installs on devices without them.

## Picture-in-Picture

New feature, opt-in (off by default): shrinks into a floating window when
leaving the app while a Facebook video or Reel is playing.

- Keeps playing in PiP: Facebook's mobile players pause the video right after
  every resize of the page, so entering PiP always paused it, and later resizes
  paused it again (traced with DevTools: the pause comes from Facebook's player
  code, not Chromium). A
  keep-playing guard, separate from focus mode, now undoes those pauses while
  PiP is engaged if the video was playing when PiP started, at most 6 times
  per 10 s; pausing from the PiP button, the lock-screen hand-off and a hidden
  page are respected. It's switched on from `onPictureInPictureModeChanged`,
  because Android 12+ doesn't call `onUserLeaveHint` when PiP auto-enters.
  Verified on emulators running Android 16, 14, 11 and 8.0 (`PipKeepPlayingJsTest`).
- A reel stays in PiP: m.facebook.com now measures the window again half a second after a resize,
  and when its width changed it draws its screens again for the new width. Entering PiP narrows
  the page to the window's 129 px, so the reel's screen was drawn again without its video, and the
  PiP window closed by itself a second in (the daily check, 2026-12-10). While in PiP the app sets
  Facebook's own `Env.vpdlen`, under which its client keeps the width it drew for, and puts the
  page's value back when PiP ends (`PIP_HOLD_PAGE_WIDTH_JS`; `PipPageWidthJsTest`).
- In PiP the page keeps the width it has on the full screen: the WebView (the main view's and the
  Messages layer's) is laid out at that width in the PiP window's shape and drawn scaled down into
  the window, so Facebook's page lays out as on the screen and never sees the window's width, which
  is what made it draw a reel's screen again without its video, write the window's size into its
  `vpd` cookie and keep a zoom after PiP (`pipKeepsFullWidth`). The fixes for those stay as second
  guards. The reel fills the window: Chromium gives such a page a visual viewport only as tall as the
  window, and focus mode sizes the video to the whole page then.
- A video buffering for a moment still goes to PiP: the PiP detector counted a reel that
  stalled for data (not paused, `readyState` 2) as stopped, so Home during a brief buffering
  stall on a slow network opened no PiP (seen in the daily live check, issues #59, #61 and #66).
  A video that has played now keeps counting as playing for 2 s after it last played while it
  buffers; one that hasn't played yet still has to load first, and a paused or ended video
  stops counting at once, so Home after a pause opens no PiP. Covered by `PipVideoDetectorJsTest`
  and `MainActivityPipTest`.
- Desktop site (Desktop layout, or a reel opened in the Messages layer): reels
  paused in PiP and every Play was undone within a second, with the view
  jumping between sizes. Facebook's desktop player pauses any video whose
  player is less than 50% inside the viewport (its
  `evaluateVideoAutoplayPauseOnInvisibleRule:50%`, which outranks a user's
  Play), and in the small PiP window the page is laid out at window size, so
  the player never is. `pip_visibility.js`, installed as a document-start
  script in both WebViews, wraps `IntersectionObserver` so that while PiP is
  engaged the PiP video's player reads as fully visible, and re-sends that on
  PiP entry; Facebook then resumes the reel itself. Needs a WebView with
  document-start scripts (Chrome 87+). Verified on the Android 16 emulator, in
  Desktop layout and in the Messages layer (`PipVisibilityJsTest`).

- Detects playback via a lightweight JS bridge (ignores muted feed autoplay).
- Native resume control (Play/Pause) on the PiP overlay, since
  Android/Chromium auto-pauses WebView video on PiP entry and there's no
  public API to override that.
- Page chrome hidden while in PiP so only the video shows, filling the
  window — not just a shrunk copy of the whole page.
- Portrait-video window ratio is selectable from Settings: 4:7 (the
  recommended default), 2:3, 3:4, or 9:16. Changes are applied immediately.
- Landscape videos auto-match their detected source ratio (including 7:4, 4:3,
  and 16:9), clamped to Android's supported PiP range, with 16:9 fallback
  when dimensions are unavailable.
- The 4:7 default trades a small top/bottom crop for reliable sizing on
  devices that render a true 9:16 window oversized or clipped off-screen.
- On Android 12 and newer, the WebView bounds are supplied as the PiP source
  rectangle to preserve smooth system transitions.
- Two other injected UI elements (the download button, the clipboard-copy
  button — see Testing above) are force-hidden while in PiP and restored on
  exit, since they're wanted controls in the normal view but obstructive in
  a small floating window.
- A permanent, silent-unless-triggered sanity check runs after PiP's page
  chrome is hidden: if anything is still unexpectedly visible, it's reported
  by tag/id/class through the existing `AstryxbookPiP` logcat channel. This
  class of bug (an element leaking into the PiP window past known hiding
  rules) has come up three times — the page toolbar, the download button,
  the clipboard-copy button — each only found by live DevTools or reading
  the offending script's source. This lets the *next* one be diagnosed from
  an ordinary field `adb logcat` capture instead of needing a reproducible
  live session.
- The video fills the PiP window exactly: it's sized to the visual viewport
  (the visible area) in px and re-fitted whenever that resizes. Neither CSS
  unit worked everywhere: on the Reels tab Facebook's reel wrappers (the
  video's own ancestors, deliberately left untouched) keep their full-screen
  width, Chromium zooms the page out and a `100vw` video covered only the
  window's top-left corner; for a video playing inline in the feed the
  fixed-position containing block keeps its full-screen size, so `100%` made
  the PiP window a zoomed-in crop. Resizing the wrappers also fixed the zoom
  but made Facebook pause the reel.
- Rotating the phone during PiP keeps the reel: the PiP window doesn't
  change size, but Facebook read the rotated screen on `resize` and dropped
  the reel for `/watch/`, laid out at PiP size. While in PiP the page now
  reads the screen values from PiP entry (`screen` size, orientation,
  `window.orientation`); the real ones are restored, with one `resize`, on
  exit.
- "Keep audio when screen locks" (opt-in, off by default, shown under the
  PiP settings): locking the screen while a video is in PiP hands its audio
  off from the WebView to a native Media3 player in a `mediaPlayback`
  foreground service, with lock-screen media controls. Unlocking (or
  returning to the app) hands playback back to the WebView video at the same
  position, resuming only if it was still playing. The page video stays
  muted in between, since Facebook restarts it on its own after unlock. The
  service only accepts this app's own controller (trusted system controllers
  get transport controls only). It is bound idle at PiP entry and only goes
  to the foreground at screen-off, so no notification shows during ordinary
  PiP use.
- Lock-screen audio works again for Facebook's current player. Facebook now
  plays most videos through Media Source Extensions (a `blob:` source the
  native player can't open), so every lock skipped the hand-off and the audio
  stopped. The hand-off now uses the MP4 that Facebook's player carries in
  `data-video-url` (the same file video downloads use), which is the SD
  version.
- A reel pinch-zoomed before going to PiP showed only the zoomed-in part of the page in the PiP
  window: the video cropped in a corner, Facebook's labels around it. In PiP the page is now
  zoomed all the way out, so the window shows its whole width as usual; checked on entering PiP and
  after each return from the lock screen. Leaving PiP puts the zoom back.
- The PiP window went black every time (seen with v1.32.6 on a Galaxy A56): Facebook's reels scroller
  re-wraps the video after PiP's focus mode has marked the video's boxes to keep, and the new,
  unmarked wrappers were hidden with the rest of the page, so the video collapsed to nothing. While
  PiP is on, a separate script (`PIP_KEEP_CHAIN_JS`) now marks any new box around the video and
  keeps it visible; it stops when PiP ends. Covered by `PipFocusModeJsTest`.
- Lock-screen audio from PiP: a long lock ended the video on the lock screen (the player stopped
  at its end); on unlock the page's video was set to its very end, which Facebook takes for a
  finished video, so it closed the viewer: the PiP window went black, the sound stopped, and
  enlarging it showed the feed instead of the video (seen on a Galaxy A56, 260 s video). The
  lock-screen player now loops the video, and the hand-back starts the page's video over rather
  than at its very end. Covered by `PipHandoffJsTest`.
- Closing the app's screen for good (it finishing, or Android destroying it while the app stays in
  memory) left its page running: a video there went on playing, with its sound, in the
  background. The page is now destroyed with the screen. Found by the app-level tests, where
  every closed test screen kept its page; covered by `PagesAndSettingsTest`.
- The app could crash when the PiP window closed (or the app was closed) while the page was still
  reporting the video's state: Android refuses PiP settings for an activity that is going away.
  Those updates are now skipped then. Found by the live-Facebook checks (`LiveFacebookCanaryTest`).
- An empty PiP window closes: Facebook can take the PiP video off the page (a reel left paused with the screen off for minutes went, the
  page back at Home), which left a black PiP window with nothing to play (seen on a Galaxy A56,
  Android 17). With PiP on, a separate script (`PIP_VIDEO_GONE_WATCH_JS`, after focus mode) watches
  the video focus mode marked; once it has been off the page for 3 seconds (Facebook re-wraps it
  for a moment at times), the page tells the app (`pipVideoGone`) and the PiP window closes, the app
  staying in the background where it was. PiP doesn't move on to the next reel. Covered by
  `PipVideoGoneJsTest` and `MainActivityPipTest`.
- The PiP window still went black after a long lock (v1.34.0, a reel paused in PiP and the phone
  unlocked an hour later): Facebook reloads the whole page as the screen comes back on, and the
  check above went with the old page. A page that finishes loading during PiP, after focus mode
  ran on an earlier one, now closes the window too; the same page finishing an in-page
  navigation (it still carries the mark focus mode left) doesn't. Covered by `MainActivityPipTest`.
- After a long lock in PiP, the PiP window showed the whole Reels page, in landscape (v1.35.1 on a
  Galaxy A56): Samsung's memory cleanup had killed the app's process during the lock, and on
  unlock Android started the app again inside the PiP window it left, at its start page, with no
  video (so with the default 16:9 window). An app that starts inside a PiP window now closes it and
  stays in the background. Covered by `MainActivityPipTest`.
- After the app closed an empty PiP window, opening it showed the feed laid out a third of the
  screen wide (the PiP window's width), and reloads and Home didn't help; only a force stop did
  (v1.35.2 on a Galaxy A56). m.facebook.com's client sends the device's details, screen size
  included, once per session and notes when in sessionStorage
  (`sharedprefs.web.last_device_info`), so pages loaded while the app was in PiP left Facebook with
  the PiP window's width. Back from an empty PiP window, the app now drops that note and reloads the
  page once the window is full size (checked live: the client sends the details again and the page
  is laid out for the screen). Covered by `MainActivityPipTest`.
- The empty PiP window now closes about half a second after its video goes when the page has no
  video left at all (Facebook back at Home), instead of after 3 seconds; seen live on a Galaxy A56,
  the window was black for those 3 seconds (and still for a moment with a 1-second wait). With another video still on the page (Facebook may be
  swapping the player) it still waits 3 seconds. Covered by `PipVideoGoneJsTest`.
- Opening the app after that showed the narrow feed for a moment before the reload put it right.
  The app's loading screen now covers the page from the moment the empty PiP window closes until
  the reloaded page is ready (at most 8 seconds).
- A page that started and finished loading within one frame (a page from the cache, say) never got
  the app's scripts, PiP, Keep screen on or sharing: they ran when the app saw the page's loading
  state change, and it hadn't changed. Each WebView now counts the pages it starts (`PageStarts`,
  from the WebView client; Facebook's in-page navigation starts none), and those effects run on a
  new page too. Found through a test that failed now and then in CI
  (`theAppsScripts_runOnFacebooksPages`); covered by
  `theAppsScripts_runOnEveryPage_evenOneThatLoadsWithinAFrame`, which failed every time before.
- While in PiP the app sends the window only updates that change it (its ratio or the Play/Pause
  button), and keeps the window's ratio when Facebook switches the video's quality (a ratio change
  under 2%, which would otherwise resize the window). Covered by `PipWindowParamsTest`.
- Correction: v1.35.8 described this as the fix for a pinched PiP window "going back" when the
  fingers lift, and also held a pause the page reported for 1.5 seconds. Neither was the cause:
  logs on the phone (One UI 9) show the window keeping its size through every update. It stops at
  Android's largest PiP size, which for a portrait reel is about half the screen's width (see
  Known limitations). The 1.5-second hold is gone; the window's button shows a pause at once again.
  `MainActivityPipTest` now resizes the PiP window of a portrait reel and of a landscape video
  (a pinch) and checks it keeps that size through the app's Play/Pause updates.
- A video opened from the Reels tab came back zoomed in (about 2x) after its PiP window had been
  resized. Facebook keeps such a video page at its full-screen width, so the PiP window shows it
  zoomed out; a resize left it at normal scale in the small window, and on the way out Chromium
  kept the narrow width the window had shown. Leaving PiP now puts the page back at the zoom it
  had before (none, or the user's own pinch zoom). Covered by
  `aZoomThePageTookInPip_isUndoneOnLeavingIt` and `PipExitZoomTest`.
- That reset waited for the window to settle, so the video still showed zoomed in for about a
  second. Each resize of the PiP window now zooms the page all the way out again right away, as
  entering PiP does, so it comes back at its normal zoom (the reset stays as a backstop). Covered by
  `aResizedPipWindow_showsThePageZoomedOutAgain`.
- After PiP, later pages could stay laid out for the PiP window's width. In PiP Facebook can write
  the window's size into a session `vpd` cookie of `m.facebook.com` alone, which outranks the
  `.facebook.com` one its server lays pages out by (seen on the emulator after the PiP tests;
  WebView keeps session cookies across restarts). The app now expires that host-only cookie when
  PiP ends and again whenever it comes back to the front out of PiP: a PiP window entered and left
  within a moment can end with no PiP callback at all. Covered by
  `comingBackToTheApp_dropsTheViewportCookiePipLeft` and the live check `aReel_keepsPlayingInPip`.

## Sharing, text size, shortcuts and developer options

- **Share into the app:** a link shared from another app (the share sheet's Astryxbook
  entry) opens Facebook's share dialog for it. Shared text without a link can't be posted
  through Facebook's web share, so the app just opens and says so.
- **Share this page:** the share button at the top of Settings sends the page you're on
  (the Messages layer's while it's open) through the system share sheet, as a
  `www.facebook.com` link without tracking parameters.
- **Page zoom** (Settings, was *Text size*; 100% by default): 85% to 150%. The main view
  zooms whole pages (`page_zoom.js`, a document-start script): text, pictures and buttons
  together, laid out by Facebook to fit the screen, so nothing overlaps. Text size alone never
  lasted: m.facebook.com cancels WebView's text zoom on every load (it divides its font sizes
  by it, because its server-side layout uses fixed boxes), so the setting only showed until the
  next page. The script gives Facebook's viewport `<meta>`s the window's width divided by the
  zoom and corrects the viewport size Facebook reports to its server (its `vpd` cookie); a
  change of zoom sets that cookie and reloads the page. Pages in PiP keep Facebook's own
  viewport, so PiP is unchanged, and *Wrap text when zoomed* counts pinch zoom from the page
  zoom. Zooming out uses WebView's wide viewport. The Messages layer keeps the text zoom:
  the desktop site lays itself out in the browser and keeps it across loads (checked: 130%
  makes its text 1.3 times as big after a reload).
  Covered by `PageZoomJsTest` and `TextZoomTest`.
- **Copy a post's text:** hold a finger on a post's text to copy it, as in the Facebook app (with a
  buzz; Android 13 and later show what was copied, older ones a "Text copied" note). The mobile site
  doesn't let its text be selected. Only the post's own text is copied, whole, its lines as the
  author wrote them; a post cut short at "See more" is opened first, or, where Facebook only clamps
  it (its whole text already in the page), copied whole without the "See more". Facebook's "See more"
  button is made unselectable: since late November a page's first hold on a post selected its word
  and cancelled the touch, so the first hold copied nothing. Holding a name, a link card
  or a comment does what it did before (a comment's own menu has Copy). `copy_post_text.js` (main
  view), its lines joined by `server_lines.js`, shared with *Wrap text when zoomed*. Covered by
  `CopyPostTextJsTest` and `PageBridgeTest`.
- **Launcher shortcuts:** long-press the app icon for Messages, Notifications and
  Marketplace. Messages opens where the Messages tab would (the Messages layer when
  *Messages in desktop mode* is on); this also applies to Messages links from other apps,
  which used to land on Facebook's "Open Messenger" page.
- **Tracking parameters:** links leaving the app (to the browser, another app, the share
  sheet) lose Facebook's trackers (`fbclid`, `__cft__`, `__tn__`, `mibextid`, `rdid` …),
  campaign tags (`utm_*`) and the usual ad click IDs, and `lm.facebook.com` redirects are
  unwrapped like `l.facebook.com` ones. Fixed along the way: query values were
  percent-encoded twice (`%20` became `%2520`), `#fragments` were dropped, and a parameter
  without `=` left the whole link uncleaned.
- **WebView debugging is now a developer option** (off by default): tap the version at the
  bottom of Settings seven times, then turn on *WebView debugging* to use `chrome://inspect`
  on a release build. Debug builds always allow it. Before, it was always on, so anything
  with USB debugging access could drive the logged-in page.
- Both WebViews pin file access off and Safe Browsing on (compose-webview's defaults today)
  and switch geolocation off.
- CI: third-party GitHub Actions are pinned to commit SHAs (the release job holds the
  signing keystore); Dependabot keeps the pins current.

## Wrap text when zoomed

- **Wrap text when zoomed** (opt-in, off by default; shown under *Pinch to zoom* while that
  is on), like Opera's *Text wrap*: after a pinch-in settles, the post and comment text
  near the screen is narrowed to the visible width so its lines wrap on screen, and the
  view is panned so the text filling most of the screen starts at its edge (the right edge
  for right-to-left text). Text that starts further in, like a post's header or a comment
  next to its avatar, is narrowed further so it also ends at the screen edge. Panning
  while zoomed wraps text as it comes into view without moving the view, and so does text
  Facebook adds while zoomed (more comments, *See more*, which keeps reading where it
  left off); zooming back out restores the page. Elements that hold a video are never
  restyled (Facebook's reels controller pauses the reel), and the text under the middle of
  the screen is kept in place while blocks above it grow taller.
- Facebook's mobile site lays text out on its server: line breaks are already in the text
  (`white-space: pre`) and every box around it has a fixed height. Wrapped text gets
  `pre-wrap`, the server's line breaks become spaces again (the author's own breaks stay;
  `server_lines.js`, which Copy a post's text shares),
  and the boxes around it grow by as much as the text did. Hebrew text in an English page
  moves to the right side of its box, where the view lines up with it.
- Android's WebView has no built-in equivalent (the old narrow-columns layout stopped
  working in Android 4.4), so this is a page script, `text_wrap.js`. Main view only, not
  the Messages layer.

## Custom Tabs and settings backup

- **Open web links in the app** (Settings, off by default): web links from posts and chats
  open in a Custom Tab, the default browser's tab drawn over Astryxbook, instead of
  switching to the browser app. The tab uses the browser's own cookies, never this app's
  Facebook login. Other links (email, phone, other apps) behave as before.
- **Export and import settings** (Settings): saves every setting to a small JSON file
  through the system file picker, and restores them from one, on this phone or another.
  Only known settings with the right type are imported. Developer options and WebView
  debugging never travel, so a shared settings file can't turn on remote debugging.
  A choice setting (PiP shape, Keep screen on, Page zoom, App lock) is imported only with one of
  its own choices: a file with a PiP shape Android refuses ("1:50") left PiP never opening, with
  nothing in Settings to show why (`EXPORTED_STRING_CHOICES`, `SettingsBackupTest`).

## Keep screen on

New setting (Settings → *Keep screen on*, off by default): *While a video
plays* keeps the screen from timing out while any video on the page is
playing and shown (muted feed videos included, in the feed and the Messages
layer); *Always* keeps it on whenever the app is on screen. It sets the view's
`keepScreenOn`, so it never applies in the background and doesn't interfere
with the window flag fullscreen video already sets.

## App lock, log out and frame restrictions

- **App lock** (Settings, off by default): asks for your fingerprint, face or screen lock
  when the app opens, and again after it's been out of sight for the time you pick (right
  away, 1, 5 or 15 minutes). A video in PiP or playing on the lock screen keeps going
  underneath; locking leaves fullscreen video and closes Settings, which draw above it.
  While it's on, Recents shows no preview of the page (Android 13+). Needs a screen lock on
  the device; it can't be turned on without one.
- **Log out and clear data** (Settings): removes the Facebook login, cookies, cache, site
  storage and copied images from the app, keeping your settings.
- **Copy to clipboard only for Facebook itself**, like downloads: the clipboard bridge
  takes messages only from the main frame of a Facebook or Messenger page
  (`AstryxClipboard`, a web message listener), so an ad or embed can't fill the clipboard.
  WebViews without message listeners keep the old interface.
- **The rest of the page bridges are for Facebook itself too.** Opening Settings, the
  status bar colour, the video state behind PiP and "Keep screen on", and the Messages
  layer's navigation now go through one message listener (`AstryxPage`) that only the main
  frame of a Facebook or Messenger page can reach. Before, any ad or embed could open
  Settings, change the bar colour, keep the screen on by faking a playing video, or reshape
  the PiP window. WebViews without message listeners keep the old interfaces. The Material
  You colours stay a plain interface: they're read-only and only give out the theme colour.
- **Readable status bar in Settings and over Messages**: the Settings screen now gets dark
  status and navigation bar icons on its light background (it's its own window, so it never
  picked up the app's setting), and with Messages in desktop mode open, the system bars take
  the Messages page's colour (dark when Facebook's desktop dark mode is on) instead of staying
  the main page's white.
- **No third-party cookies**: embeds from other sites (ads, link previews) can't set or read
  their cookies inside the app, so they can't track you across pages. Facebook and
  Messenger themselves are unaffected.
- **No Google Ads pixel**: every m.facebook.com page loaded two hidden frames
  (`www.fbsbx.com/paid_ads_pixel/`) with Facebook's own Google Ads remarketing tag, which
  pulled in Google's gtag.js and reported the visit to doubleclick.net and google.com (about 18%
  of the feed's first-load data in a capture). The WebViews' client now answers those frames
  with an empty response, so none of it loads; nothing on Facebook's pages depends on them.
  Always on, in the main view and the Messages layer. Covered by `AdsPixelTest` and
  `AdsPixelBlockTest`.
- **Iframes can't open other apps.** Only the page itself can send a link out of the app;
  a navigation inside an ad or embed frame stays in that frame, so it can't open the
  browser or another app without a tap.
- **Lock when the screen turns off** (Settings, under App lock, off by default): turning the
  screen off locks the app at once, whatever the grace period you picked. The grace period is
  for a quick trip to another app (picking a file, sharing), not a phone put away.
- **Block screenshots** (Settings, off by default): screenshots, screen recording, casting and
  the Recents preview show the app as black (`FLAG_SECURE`), on every Android version. Settings
  picks it up the next time it opens.
- **Clear cache when leaving** (Settings, off by default): the WebView's HTTP cache (the photos,
  videos and pages Facebook sent) is emptied each time the app goes out of sight. The login,
  site data and copied images stay. Pages load slower and use more data afterwards.

## UX pass (October 2026)

From a hands-on pass through the app in light and dark mode on an emulator.

- Material You works: the theme now follows the setting (it never got `dynamicColor`, so
  the page script swapped Facebook blue for Facebook blue). The Facebook-blue schemes are
  filled in with Facebook's own greys, so Settings, switches and dialogs no longer mix in
  Material's default purple, and the dark switches are white on blue.
- Night themes have a dark parent, so the page sees `prefers-color-scheme: dark` in dark mode.
  m.facebook.com still keeps its own Dark mode switch (Facebook menu); the AMOLED Black text
  now says so.
- The status bar icons are re-applied after a system light/dark switch (they went white on
  Facebook's white page), and the bar is black over Facebook's photo, video, reel and story
  viewers. The page reports the colour under the bar once a second, not only when the
  `theme-color` meta changes.
- Back on the feed sends the app to the background instead of finishing it, so coming back
  keeps the page instead of reloading the feed.
- The download and copy buttons show only on a viewer's own URL, not on a Page's Videos or
  Photos tab, where the download button floated over the header.
- Settings opens from every page: a gear in the top bar of Pages, profiles, Notifications…,
  and the feed's gear has the round backdrop of Facebook's header buttons. The feed's gear no
  longer shows over the tab bar on another page loaded directly.
- Settings: sections with headings (Feed, Appearance, Video, Messages and links, Privacy and
  security, Backup); Log out in red; "Reload to apply" (was "Apply Immediately?") shows only
  after a change that needs the page reloaded; Customize feed has a "Hide from your feed"
  title; Page zoom explains that the whole page grows together; App lock without a
  screen lock opens the security settings; "Open Facebook links here" explains what to pick
  first; the header buttons are 48dp and sharing the page keeps Settings open.
- Facebook's Messages tab, with Messages in desktop mode off, offers desktop mode instead of
  a raw `fb-messenger://` link; other app links name only their scheme, and a link no app can
  open says so.
- "Share via…" in Facebook's share sheet hands the post's link to the Android share sheet.
- Downloads are named `Facebook_<date>_<time>`, saving the same file again points at the
  first copy, and a snackbar offers Open.

## Start on Feeds

- **Start on Feeds** (Settings → Feed, off by default): the app opens on Facebook's Feeds (the
  newest posts from friends, groups and Pages first) instead of Home. A link the app was opened
  with still opens its own page, and Facebook's Home button still goes to Home. Back on Feeds
  works as on the feed: it scrolls to the top, then leaves the app.
- m.facebook.com has no web address for Feeds: its menu entry shows Feeds in place, and every
  Feeds-looking address (`?sk=h_chr`, which the first version used) redirects to Home. So the
  app opens the menu (`/bookmarks/#astryx-feeds`) and `open_feeds.js`, a document-start script,
  presses its Feeds entry (found by its icon, the same in every language) with the menu hidden.
  If the entry doesn't show up, Home opens; logged out, the login page shows. Covered by
  `StartPageTest` and `OpenFeedsJsTest`.

## Facebook notifications

- **Facebook notifications** (Settings → Notifications, off by default): while the app is
  closed, every 15 minutes (Android's shortest period for background work, and only with a
  network), the app checks for new Facebook notifications, unread chats and friend requests and
  posts an Android notification with the count ("3 new notifications on Facebook"). A tap opens
  that tab in the app. Turning it on asks for Android's notification permission (Android 13+).
- The check fetches `m.facebook.com/notifications/` with the app's own Facebook login (the
  WebView's cookies, user agent and navigation headers; cookies Facebook sets go back to the
  WebView) and reads the unread counts from the tab bar in the HTML. Facebook labels those tabs
  in English in every language ("Notifications, 3 new, 4 of 5"), so the count works whatever
  Facebook's language; the notifications' own text isn't read. About 120 KB per check. On
  2026-12-15 Facebook capitalized the labels ("notifications, …" until then) and named Home's
  "Home feed": no count was read, so no notification came, until the labels were read in any case
  and by their last word.
- New unread means more than when the user last saw the app: the counts on the page's tab bar
  are recorded when the app leaves the screen (fetched once if that page has no tab bar, as on
  Feeds). Fewer unread updates a notification quietly; none removes it; opening the app removes
  them all. Nothing is notified while the app is on screen. Covered by `FacebookCountsTest` and
  `FacebookCountsNotificationTest`.

- v1.25.1 and v1.25.2 crashed at launch: WorkManager, added for Facebook notifications, opens its
  database by reflection, and R8's full mode stripped the constructor it calls
  (`NoSuchMethodException: WorkDatabase_Impl.<init>`). A keep rule in `proguard-rules.pro` keeps
  Room databases' constructors. Debug builds and tests aren't minified, so nothing caught it.
- The two pages the app fetches itself with the Facebook login (the notification counts, and a
  memory photo's post) follow redirects to facebook.com's own https pages only
  (`utils/FacebookFetch.kt`, shared by both). Android's `HttpURLConnection` followed any redirect
  and sent the request's headers on with it, the login's cookies included: a redirect to another
  site would have handed them over. Facebook isn't known to send one; found reading the code
  (2026-11-11). `FacebookFetchTest` redirects a local server to a second one, which must get no
  request.

## Share photos and videos into Facebook

- **Your story** and **Feed** in other apps' share sheet (a gallery, the camera, a file manager),
  named and ordered like the Facebook app's own entries: photos and videos shared to the first
  open Facebook's story creator with the first one in it; photos shared to the second open
  Facebook's **Create post** with them attached, several at once. (They were *Facebook story* and
  *Post to Facebook* in v1.27.0.) The user writes the caption, adds music or text, and posts or shares: the app
  never posts anything itself. (Since the share screen, see "Story and Feed shares: the app's own
  share screen", Story and Feed show it first, and its Share has the app press Facebook's.) `activity-alias` entries for `MainActivity` tell the targets
  apart. Off-type items (a video for the feed) and items over the limits (30 photos or 10 story
  items; 40 MB a photo, 250 MB a video) are left out, with a message.
- **Set as profile picture**, **Your groups** and **Reels** complete the Facebook app's menu:
  - Set as profile picture (one photo): the app opens the user's mobile profile, presses the
    profile picture (the large square button) and the menu's **Upload photo** (found by its icon),
    and answers that item's file-input click with the photo. Facebook shows its **Preview profile
    picture** (frames, caption) and the user presses **Update**.
  - Your groups (photos, several at once): the app opens the user's groups; once they open one,
    its composer's Photo button gets the photos like the feed's. A group share waits up to 10
    minutes for the group to be picked, on the groups list and any page after it (a group can open
    as a new load), and never on another page with a Photo button (Home). v1.29.0 to v1.30.1 found
    the composer's Photo button only as a button, and a group's page renders it as a bare action
    container (no button role), so picking the group just opened its page; it's found either way
    now (checked with a real group). A group's composer then took only the first of several
    photos: its file input is single-file, and the composer adds one photo per change. Now the
    first opens the composer and the others go in one at a time through its own "Add or remove
    photos" button (the feed's "Add more photos" works the same way).
  - **A group's photos all show in its composer** (2026-12-08): given one at a time, the group's
    composer drew the earlier photos empty (`data:,`, read on the emulator; the daily check failed
    on it from 2026-12-07, the first run logged in again). Its "Add or remove photos" input now
    takes several, and given all at once in the empty composer they all show. So a group share
    opens the composer like a feed share from Home: the app taps the group's own box ("Write
    something...", the widest button in the Photo button's row; `composerFromBox`), and the
    composer's Photos button gets every photo in one change. With the box off the screen or no
    composer 8 s after the tap, the group's Photo button and the one-by-one adding, as before.
    Testing: `ShareMediaJsTest` (`group_opensItsComposerFromItsBox_andGivesItEveryPhotoAtOnce`;
    the Photo button fallback in the other group tests); live
    `sharingPhotosToAGroup_opensItsComposerWithThemAll`, which now also checks the app tapped the box.
  - **A share that finds no composer says why in the log** (2026-12-11): the daily check's group
    share failed once (`noComposer`, 8 s after the group loaded; it passed twice on a fresh emulator
    right after), and neither the log nor the check said what had happened. `share_media.js` now
    tells the app what it looked for and where, logged after the reason: `Share: the page didn't
    take the files (noComposer: box notOpened, then no Photo button at /groups/…/)`. The live check's
    failure message now reads the page when the wait fails, not before (it showed the Groups list
    the check had just left). Testing: `ShareMediaJsTest` (`feed_withoutAComposer_saysSo`,
    `group_whenTheBoxOpensNoComposer_andThePhotoButtonIsGone_saysWhy`); live, the same group share
    check, whose failure now names the page then.
  - **A group share's tap reaches the group's box** (2026-12-15: the daily check failed in three
    runs of four, its composer never opened, the page left on Facebook's "Buy and Sell"). The app's
    copy of the tab bar comes a frame after a group's page is drawn and pads the page down by its
    height (about 50 px); the box's place read before it put the tap on the row above, which since
    2026-12-15 is the group's Buy and Sell, opening its own screen (earlier the tap hit nothing and
    the Photo button fallback hid it: 12-11's `box notOpened`). The tap now waits for the box to
    hold still (three reads 0.2 s apart; 3 s at most). Testing: `ShareMediaJsTest`
    (`group_tapsItsBox_onlyOnceItHoldsStill`: the row moves down after the script starts); live,
    the same group share check.
  - Reels (one video): m.facebook.com sends reel creation to the Facebook app, so the layer opens
    the desktop site's reels page (`www.facebook.com/reels/create`, which redirects to `/reel/`),
    laid out wide like the story creator; for a reel share the layer keeps that page instead of
    handing the Reels tab to the main view. The script presses **Create reel** (found by its
    clapperboard icon's path) and gives the video to the creator, which has several video inputs
    and reads one: it tries them in turn until one is cleared (the one Facebook read). Then
    Facebook's own steps: trim, captions, music, settings, Publish.
- Feed: m.facebook.com's composer takes photos only. Its Photo button (found by its icon glyph,
  the same in every language) sets up a hidden file input and clicks it, which would open
  Android's picker; `share_media.js` answers that click with the shared photos instead.
- Story: m.facebook.com sends story creation to the Facebook app, so stories use the desktop
  site's creator (`www.facebook.com/stories/create`) in the Messages layer's desktop WebView. The
  main-feed **Create story** card and a Story viewer's **Add story** button both open this creator
  instead of Facebook's app upsell. Its
  file input takes one photo or video, so several shared items become one story each: the next
  opens in the creator once the user shares (or discards) the one before, each with its own text,
  music and trimming. When Facebook moves on after a story, the layer reopens the creator for the
  next item; closing the layer gives up the rest. After the last item, discarding it closes the
  story screen (back to where you were, as in the Facebook app) instead of leaving Facebook's
  "start a story" page open; the script waits until the page is choosing a story again, so a story
  being uploaded after Share to story is never interrupted.
- After Share to story the story screen stayed open on Facebook's stories page (your story, Archive,
  Add to story) instead of going back to the feed. Facebook used to go Home after a story was
  posted, which closed the screen; now it moves the creator in-page to `www.facebook.com/stories`
  (seen on a Galaxy A56, 2026-10-27). That page now counts as Home: the story screen closes, back to
  where you were, or opens the creator again for the next shared file. A story's own page
  (`/stories/<id>/`) still stays in the layer.
- After Share to story your new story shows at once: the story screen opens your stories on
  Facebook's stories page, where Share moves to and which already has the new one ("1 new", 1m),
  full screen like a story opened from a chat (`open_own_story.js` finds your card by its Add to
  story link, in any language; `layer_story_viewer.js` lays it out). Back closes the story screen,
  to the feed. The feed's stories tray gets the new story only some 30 seconds after the share,
  by itself; v1.35.22's feed reload didn't make that sooner and took you out of the stories you
  were watching meanwhile, so it's gone (seen on a Galaxy A56, 2026-10-27). With several shared
  files the creator still opens for each; your stories show after the last. With no story of yours
  on the page (within 5 s) the story screen closes as before.
- The story editor is laid out like the Facebook app's (`story_layout.js`): the story fills the
  screen at the phone's own width (normal-size text), the creator's tools (Add text, Add music,
  Alternative text...) are round buttons along the bottom of the story, and privacy, Discard and
  Share to story sit in a bar at the bottom of the screen. Facebook's popups (the music list, text
  style, a sticker's options) open centred under the header instead of off the screen, and text
  and music stickers can be dragged with a finger (Facebook's editor follows only the mouse, so a
  finger's drag is replayed as a mouse drag; taps stay as they are). Facebook builds the creator
  for a desktop window: a sidebar beside a preview whose 9:16 frame it sizes from the window's
  height; the script reports a window height that makes Facebook size the frame to fit the screen
  (the real height comes back once the story is shared or discarded), and finds everything by its
  role and place in the page, not its translated label. During posting, an AI-label control and
  disclosure moved outside the sidebar are hidden to prevent their text wrapping into a vertical
  column; the sidebar's own AI-label tool remains available to the layout. Choosing a story
  (before the first one,
  after Discard) keeps Facebook's own page, fitted to the screen. The story page ignores *Page
  zoom*. v1.28.0 showed the whole story, but in the desktop layout: tiny text, and a music sticker
  that couldn't be moved. Covered by `StoryLayoutJsTest`.
- The story editor is laid out again since Facebook changed its creator (2026-10-30): the sidebar
  is now a region ("Stories Creation Form") instead of a navigation, so the script found no
  sidebar and left the desktop page as it was (the sidebar across most of the screen, the photo
  pushed off its right edge). Both kinds of sidebar are found now. Covered by `StoryLayoutJsTest`
  (a fixed page of each) and the story editor's live checks.
- Discard and Share to story wait while one of Facebook's panels is open on the story (the music
  list, a song's clip bar, text style): they're dimmed, and a tap on either only closes the panel,
  as its close button (or Done) would; the next tap shares or discards. Facebook's panels aren't
  modal, so Share posted the story with the music list still open, and neither Escape nor a
  tap elsewhere closes that list (seen on a Galaxy A56, 2026-10-27). A panel that can't be closed
  that way never holds Share back: the second tap goes through. Covered by `StoryLayoutJsTest`.
- The music sticker's panel was hard to use: its four round buttons (the sticker's style) had no
  labels, the song clip bar was wider than the phone so its ✓ was off the screen, and the panel
  closed only on a tap somewhere else on the story, which nothing said (its only button,
  *Remove*, removes the song). Facebook's icon-only buttons in such panels now show their names
  under them (Facebook's own, in the user's language: "Large lyrics style", "Pause", "Done"...),
  rows wider than the screen shrink to fit, and the panel gets a **Done** button that closes it and
  keeps the song. The song list's play and save icons stay as they are.
- Story editor fixes from a phone whose account has more tools (*Apps*, *Add time*): the tools are
  laid out within the story's width (they spilled past it, shifted sideways and cut their labels),
  each with its first icon only (*Apps* has a submenu arrow too), and stay recognised however tall
  two-line labels make them. A tool's editor that opens under it in the sidebar (*Alternative
  text*: generated or custom alt text) shows as a panel with a Done that closes it through its tool.
  Popups opened with other transforms are centred too, and closed popups' hosts let taps through
  (one sat over the story and swallowed the music panel's Done). Done now clicks the story's photo
  itself. A sticker's × (and resize handles) show only while the mouse is over it in Facebook's
  editor, so a sticker added by accident (a time sticker, whose tap changes its style) couldn't be
  removed: after a finger tap the mouse is put where the finger was. Facebook's own Discard /
  Share row is hidden before anything that depends on the tools, so it no longer reappears while a
  panel is open.
- Checked live on a phone with a time sticker: a tool found in another branch of Facebook's sidebar
  (*Apps*, taller because of its submenu arrow) was hidden by the layout; tools are now any button
  with an icon and a short label (the AI label row, with its checkbox, isn't one), and one outside
  the tools' list takes the first slot of the row, its icon and label lined up with the others'.
  Labels keep whole words and all start on the same line. A sticker's × (shown once a tap leaves
  the mouse over it) was a thin grey cross on 24 px: it's now a dark round button with a white rim
  and a larger touch area. Tapping a time sticker still changes its style (Facebook's behaviour);
  its × removes it.
- The files are copied into the app's cache when shared (the sharing app's permission ends with
  the activity) and reach only Facebook's own page: `share_media.js` asks for them through the
  `AstryxShare` message listener (main frame of Facebook pages only), which sends them as binary
  messages (base64 on WebViews without them). The copies are deleted once handed over.
- Back in a composer the app opened (and other pages Facebook opens in-page) now goes back in the
  page, which shows Facebook's "Discard post?", instead of leaving the app: Back asks the WebView
  whether it can go back, as the Messages layer already did. Covered by `ShareMediaTest` and
  `ShareMediaJsTest`.
- **A story posts in the background**, as in the Facebook app: once Share to story starts posting
  (Facebook's "Posting your story..."), the creator goes out of sight and the user is back on the
  feed, free to browse or leave the app, while **Posting your story** shows in the notification
  shade. Facebook's page still does the upload, in the layer's WebView, which is kept (out of sight)
  until the story is posted; a foreground service (`PostingService`, type `dataSync`) shows the
  notification and keeps Android from ending the app, and the upload with it, while it's out of
  sight. Posted, the creator closes, with **Your story is posted** if the user wasn't looking. If
  the upload fails (Facebook's editor comes back, "You are currently offline"), **Couldn't post your
  story** says so; a tap on it, or on the posting notification, shows the creator again (Back hides
  it while it posts). Opening Messages, Create story or another share while a story posts shows that
  creator instead of replacing it. The app asks for the notification permission at the first post
  if it doesn't have it. `story_posting.js` reads the posting from Share to story's `aria-busy`
  (`"true"` while posting; read on the emulator with every request held over DevTools, 2026-11-02),
  found in the bottom row `story_layout.js` marks, never by its label. Covered by `StoryPostingJsTest`,
  `ShareIntoFacebookTest`, `MessagesLayerStateTest` and `PageBridgeTest`.
- **A feed post goes on posting in the background too**: m.facebook.com sends a post's photos over
  its WebSocket, most of them only after Post, while its snackbar says "Uploading your post..."
  (at 128 kbps up, emulator with DevTools throttling: "Posted" 40 s after Post for a 4000x3000
  photo). The post needs the page until then: closed by Android 2.6 s after Post (as it ends a
  backgrounded app that needs memory), the app lost the post, without a word (two such test posts
  never arrived). From Post until then, the app now stays in the foreground (the same
  `PostingService`, now `Posting` for stories and posts) with **Posting your post** in the
  notification shade, and **Your post is posted** follows if the app is out of sight; a tap opens
  the app. With it, a test post whose app was sent to the background and asked to close by Android
  right after Post went on uploading for 24 s and arrived, photo and all. `feed_posting.js`
  (document start, main view) wraps the page's WebSocket. Posting starts at the tap on Post with a
  photo in the composer (Post, which has no label, is the button right of the back button in the
  composer's top row; the finger's `pointerup`, since on the phone a real tap there brought no
  `click`), or as the composer closes with a photo in it and without its "Discard
  post?" dialog (a `[role="dialog"]`): not only once Facebook's snackbar shows
  (`.snackbar-container`), nor once the composer closes, which over a slow link both came seconds
  after Post. It's posted once the snackbar shows a text other than its first ("Posted", after a
  while with no text); the sockets' `bufferedAmount` couldn't tell, at 0 long before "Posted" while
  Facebook sent the photo a piece at a time. The snackbar is watched with a `MutationObserver`
  while posting: with the app in the background the page's timers ran seconds apart, and on the
  phone (Galaxy A56, v1.41.0) a brief "Posted" was missed. With no "Posted" seen, it ends without a
  word 30 s after the photo's last piece went. On the phone, a post with the app sent to the
  background and Android asked to close it kept the app (the posting notification) and arrived.
  The posting notifications (stories and posts alike) go to a channel of default importance with
  no sound or vibration, so an icon shows in the status bar while posting, as in the Facebook app:
  the low-importance channel before showed them only in the shade's Silent section, unseen on the
  phone. Android won't raise a channel's importance, so it's a new channel (`posting`); the old
  one (`story_posting`) is deleted. Covered by `PostingTest`. No text is read, so it
  works in any language. Nothing on the page was found to tell a failure. A new page in the main
  view takes the upload with it: the notification goes without a word. Covered by
  `FeedPostingJsTest`, `PostingTest`, `PageBridgeTest` and `ShareIntoFacebookTest`.
- **What's posting shows in the app, and a posted story can be seen**: once Share to story or Post
  starts posting, the creator or composer is gone and only the status bar said so (on the phone the
  user saw no sign of it). Now a bar over the top of the page says **Posting your story** (or post)
  with a progress line until it's posted (`PostingBar`). A story posted with the app on screen
  shows **Your story is posted** with **View**, and the notification of the same name does the same
  when tapped: Facebook's stories page opens in the Messages layer (`OWN_STORY_URL`, a full load the
  layer's routing lets stay) and the user's own story opens there, as after Share to story. Before,
  the posted story wasn't on the feed until the user reloaded it: the feed's stories row gets it
  about 30 s after it's posted (the stories page at once), so then Home reloads, if it's still
  scrolled to its top (within 300 px) and the app on screen. A tap on a posting notification is now
  acted on once (`Posting.tapPending`): kept as a count, an old tap opened the creator or the stories
  again on every new screen. Covered by `PostingTest`, `MessagesLayerStateTest` and
  `ShareIntoFacebookTest`.
- **Several photos shared to Story all get their turn**: the user's report, only the first one
  opened and the others were ignored. A story share hands the creator one file at a time; once a
  story posts, the creator opens again for the next one. Two ways lost the files left:
  - **"Your story is posted"** (its notification, or the snackbar's View) opened the stories page
    in place of the creator holding the next file, and the files left went with it (reproduced on
    the emulator, 2026-11-10: the app away while the story posted, then the notification tapped).
    With a story share still going it now shows that creator (`MessagesLayerState.showOwnStory`).
  - The creator opened again had 45 s to be ready, as a first one (a cold start) has, after which
    the share gave up and dropped the files left; over a slow link that comes too soon. It's now
    waited for as long as it takes (`ShareMediaQueue.started`, `__astryxShareNextStory`): the user
    is looking at it, and closing it ends the share.

  Covered by `MessagesLayerStateTest`, `ShareMediaTest`, `ShareMediaJsTest` and
  `ShareIntoFacebookTest`. Tried on the emulator with two photos (the test account, audience
  Friends, which it has none of; the story deleted after): the second came after the first posted,
  with the app on screen and with it away. No new live check: these are the app's own state and
  timing, and a live check never posts; the live story checks still find the creator's file input
  and Share to story.
- **A story share opens fast on a weak connection**: the story creator's page has the browser
  preload all 30 of its text-story backgrounds (full-size 1350x2400 JPEGs, 16 MB), which a photo
  or video story never shows. On a 1 Mbps link (emulator, DevTools throttling, warm cache) they held
  the shared photo's editor back for 84 s, and its music list for another 22 s. During a story
  share the app answers them empty (`StoryBackgrounds`, in the WebViews' shared client) while the
  shared files wait: the editor is now usable after 3-4 s and the music list after about 3 s more.
  Once the files are taken they load as usual (a text story made there afterwards), and Create story
  on the feed loads them. A first share after the cache was emptied still waits for Facebook's
  scripts (4.6 MB: 32 s at 1 Mbps), so *Clear cache when leaving* makes every share that slow.
  Covered by `StoryBackgroundsTest` and `ShareIntoFacebookTest`.
- **A Feed share opens fast on a weak connection when Home is showing**: a load of
  `m.facebook.com/composer/` has Facebook's server draw all of Home's feed first (about 290 KB of
  screens over its WebSocket, while ~530 KB of feed photos load), so at 1 Mbps (emulator, DevTools
  throttling) the composer showed after about 9 s and the shared photo's preview after 7-16 s. With
  Home showing, the share now opens the composer from Home's own "What's on your mind?" box, which
  the server draws alone: composer in under a second, preview in about 2 s. The box is the widest
  button in the row of Home's Photo button (any language), and the app taps it for real (a script's
  click() made Chromium's Back skip the composer's history entry, and Back left the app). With the
  box off screen (the feed scrolled down) or covered, or no composer 8 s after the tap, the app
  loads the composer page as before; a share that starts the app does too. Covered by
  `ShareMediaTest`, `ShareMediaJsTest` and `ShareIntoFacebookTest`.
- An old share no longer comes back. Android creates the app again with the intent it was first
  started with: after a change of font size or language, when the user returns once its process was
  killed in the background, and from Recents after it was closed (then marked
  `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`). The app took that as a new share each time: the photos
  were copied and put in Facebook's composer again (tried on the emulator, 2026-11-11: share to
  Feed, Home, `am kill`, open the app), or, their permission gone, it said there was nothing to
  share. Now a share is taken once (`startRequest` in `IncomingIntents.kt`); an intent from Recents'
  history opens the start page, a link included. Covered by `IncomingIntentsTest`,
  `ShareIntoFacebookTest` (the app created again; a share marked as from history) and `LinksTest`.
- A page left over from an earlier share no longer ends the next one. A share's page waits up to
  20 s for Facebook's composer (45 s for the story creator) and then tells the app it gave up, which
  ended whatever share was in progress: a new share made meanwhile lost its files, with "Couldn't
  open Facebook's composer" said for the old one (found in CI, 2026-12-09: a feed share's page from a test
  five before gave up during a story share, whose second photo never got its creator). Each page
  message now carries its share's number (`ShareMediaQueue.id`), and the app ignores an earlier
  share's (`ShareMediaBridge`). Covered by `ShareIntoFacebookTest` (an earlier share's failure, then
  a file asked for and given). No live check: it's between the app and its own script, whatever
  Facebook's page.
- **♪ no longer waits for good on "Getting your story ready for music…"** (the phone, 2026-12-18,
  v1.64.12). A story of three photos failed in the background at its second story (its song wasn't
  found again in the editor loaded for it), and a story shared next took over that share's editor,
  which never took the new photo; the share's photo copy was then deleted when the editor's share
  was given up, and every ♪ after it waited for a photo that was gone. Now a new share always loads
  a fresh editor, the share screen's own photo copies are deleted only when the share ends
  (`ShareMediaQueue.clear` keeps a share's kept files; a page's failure releases them as its finish
  does), an editor that refuses the screen's photo is loaded again, and ♪ says music isn't
  available as soon as the page fails the photo instead of after 2 minutes. Covered by
  `ShareMediaTest` (kept files stay) and `ShareIntoFacebookTest`. No live check: it's the app's own
  files and queue, whatever Facebook's page.
- **A story of several photos waits for you when you leave the app in the middle of it**, and a
  notification ("Open Astryxbook to finish sharing", how many are shared so far) takes you back.
  Facebook's story editor and its music search work only with the app on screen, and the app's own
  steps that run its page scripts as pages load pause while it's away (Compose stops with the
  activity), so a share left after its first story (Home, the screen off) froze, and its timeouts
  ran out meanwhile: on the phone (2026-12-18) the second story's song was "not found" with the
  screen off, and stories 2 and 3 were never posted, unsaid. Now the share's wait for each story
  (`NATIVE_SHARE_SEND_MS`) counts only time on screen (`AppShown`), a song put in while the app left
  is tried again once it's back (`StoryMusic.applyOnScreen`), and the notification is taken away on
  return. Tried on the emulator: Home 1.5 s after Share, 150 s away, back: the song went in 9 s
  later. Covered by `AppShownTest` (no live check: the app's own timing) and `ShareIntoFacebookTest`
  (left after Share: the notification, the share still going on return); the story-music live
  checks still pass.
- **♪ gives up after 45 seconds on a weak connection, with Try again** (2026-12-24; the phone on a
  weak mobile signal waited 4 minutes on "Getting your story ready for music…", then said music
  isn't available, where the Facebook app's own music came quickly). Facebook's music panel now gets
  `musicOpenMs` (45 s; the emulator's good connection took 20 to 25 s) from ♪ to open (`NativeShareController.onMusic`); past it the picker says
  Facebook's music is slow on this connection and offers Try again (`MusicPicker`,
  `NativeShare.musicSlow`, `onMusicAgain`: the editor loaded again for the photo, a song it has kept).
  While it waits, the picker says which step it's on: "Sending your photo to Facebook…", then
  "Opening Facebook's music…" once the editor has the photo (`NativeShare.musicOpening`).
  docs/decisions/0011. Covered by `MusicPickerTest` (the steps, the message and Try again) and
  `ShareIntoFacebookTest` (the limit reached, Try again loading the editor again and waiting anew,
  with a 3 s limit). No live check of the limit: a live check can't make the connection weak. The
  story-music live checks stop waiting when the picker gives up, and say so, and check that the
  opening step was shown.
- **The music picker blames the connection only when Android says it's weak** (2026-12-24, Ofir's
  question whether the phone's signal data could confirm a weak signal). At ♪ and when it gives up,
  the picker reads the connection (`utils/ConnectionReading.kt`: what it is, a VPN, the data SIM's
  bars, the signal's dBm, Android's speed estimates; under a VPN, what Android says it runs over, the
  dBm from the one network of that kind; never throwing) and logs it
  ("Music: the connection at the tap: …", and on the "Facebook's panel" line). Past the limit it says
  "slow on this connection" only when either reading was weak (`ConnectionReading.weak`: no
  connection, 1 bar, Wi-Fi at -80 dBm or under, an upload estimate under 1,000 kbps; no connection
  at the limit with the app away counts as unknown), else
  "Facebook's music is taking too long right now" (`NativeShare.musicOnWeakConnection`). No new
  permission. docs/decisions/0012. Covered by `ConnectionReadingTest` (what counts as weak, the log
  text, the network read: a VPN over Wi-Fi with mobile data up too, over both, over none), `MusicPickerTest` (both messages) and `ShareIntoFacebookTest`'s limit test (a weak reading,
  then a good one, through `connectionReader`). No live check: the readings are Android's, not
  Facebook's page, and a live check can't make the connection weak.

## Camera for a page's file request

- **Take a photo or record a video** where Facebook asks for a file (Home's and the composer's
  Photo button, a comment's or a chat's attachment). A page's file request opened Android's picker,
  which only shows what's already on the phone. Where the request takes what a camera makes (a
  JPEG photo, an MP4 video: `captureKinds` reads the input's `accept`), the app now asks first
  (`AttachSourceDialog`): **Photos and files** (the picker, as before), **Take a photo**, **Record
  a video**. As Chrome asks on the same button. A request the camera can't answer (documents)
  opens the picker at once, and an input that asks for the camera itself (`capture`) opens it
  directly. Share to Feed and the other share targets are unchanged: `share_media.js` answers
  those clicks itself.
- The camera app fills one file in the app's cache (`cache/captures`, through the app's
  FileProvider; older than a day, deleted; all deleted by Log out and clear data, which now also
  deletes the last share's copies). The app declares the CAMERA permission for Messenger calls, and
  Android refuses to open the camera app for an app that declares it without holding it: it's
  asked for when the user first picks the camera, not when the choice shows. A capture the camera
  app gave up on (an empty file) and a choice dismissed answer the page with nothing: a request
  left unanswered keeps the page's next one from coming.
- Tried on the emulator (2026-11-11): Home's Photo button, Take a photo, the permission prompt,
  the camera app's photo in Facebook's composer; the draft discarded. Covered by
  `CameraCaptureTest`, `AttachFromCameraTest` and the live check
  `homesPhotoButton_asksWhereThePhotoComesFrom`.

## Settings closed with Back

- A page setting (Remove ads, a Hide option, Material You, AMOLED Black, Desktop layout, sticky
  tab bar, pinch to zoom...) changed in Settings and left with Back or the back arrow now applies,
  as **Reload to apply** does: the page reloads with it. Before, only that button applied it:
  left with Back, the page kept its old scripts until the app was restarted, and Settings opened
  again took the new value as already applied and offered no button. Closed with nothing changed,
  the page is left as it was. Found by the second audit pass (2026-11-12); covered by
  `PagesAndSettingsTest`.

## Saving long videos

- The Download button saves a video of any length. The page used to fetch the file and hand it
  to the app as one base64 string: several times the video's size in memory at once (the string,
  its JSON message, the app's copy of it, the decoded bytes), against the 192 MB the app may
  use, so a long video failed with "This video can't be downloaded". Now the page hands the app
  the video's address on Facebook's media servers, and the app fetches it and writes it to
  Downloads as it arrives ("Saving to Downloads…" while it does). Only `fbcdn.net` addresses over
  https are fetched, redirects included, and only what the server labels a photo or video. A
  photo saved this way keeps its own JPEG (it was turned into a PNG several times its size). A
  `blob:` or `data:` file the page makes itself still goes the old way. Found by the audit
  (2026-11-12). Covered by `MediaDownloadJsTest`, `SaveToDownloadsTest` (a file bigger than the
  app's memory), `FacebookFetchTest` and the live check
  `aReelsDownloadButton_savesTheWholeVideoToDownloads`.
## Sharing big videos into Facebook

- A video shared to Your story or Reels (up to 250 MB) reaches Facebook's creator whole. The
  app read each shared file whole and handed it to the page in one message: a video bigger than
  the memory the app may use (192 MB on the emulator) failed with an `OutOfMemoryError`, and the
  creator got nothing (tried on the emulator with a 256 MB file, 2026-11-12). Each file now goes
  in 4 MB pieces, the next read only once the last is posted, then an end mark; the page puts
  the pieces together, and leaves out a file the app couldn't read whole. Found by the audit.
  Covered by `ShareHandOverTest` and `ShareMediaJsTest`.

## Messages layer: Back and no connection

- **Back in the Messages layer always does something.** Back asks the layer's page first (close
  the photo, go back to the chat list); when the page didn't answer (busy, or its scripts not run
  yet) Back did nothing at all, as it once did in the main view (fixed there 2026-10-30). Both now
  go through one helper (`askPageForBack`): without an answer in 3 s the layer steps back a page,
  or closes.
- **Back no longer closes the Messages layer under a popup the page was about to close.** The wait
  for the page's answer was 1.5 s, and a busy moment went past it: the daily check of 2026-12-18
  had the layer close under a chat's open emoji picker (once more on the emulator that day, in 7
  runs). Timed on the emulator with the picker open, the page's own part takes about 20 ms and the
  answer comes in 26 to 48 ms, once 711 ms: the time goes to the page or the app being busy with
  something else, not to closing the popup. Back now waits 3 s (both views), which only a page that
  never answers takes. An answer that comes later still is logged with how late it came ("Back:
  the page answered … ms after Back, too late").
- **Try again in the Messages layer.** A chat or page in the layer that Facebook can't be reached
  for showed the browser's own error page, with no way to load it again but closing Messages. It
  now gets the same Try again screen as the main view (reloading by itself when the connection
  is back).
- Found by the audit (2026-11-12). Covered by `MessagesLayerBackTest` and `ConnectionErrorTest`.
- 2026-12-22: **three more waits for Facebook's page have a limit.** What the app asks a page
  (`evaluated`, `NavigatorEval.kt`) was waited for without one, so an answer that never came stopped
  what asked for good. After 5 s now: the page with your story, opened after Share to story, closes as
  when the story isn't found; the link for Send as a message is offered to the chat again; and Home's
  stories row is looked at again after a story is posted. Files: `NavigatorEval.kt`,
  `MessagesLayer.kt`, `PostingOnScreen.kt`. Testing: `NavigatorEvalTest`; no live check of its own, as
  Facebook's page can't be made to leave a call unanswered. Found while fixing the same in the music
  picker, never seen.

## Posting: the right post, said once

- **A post in a group no longer opens another post.** After a post from a composer opened outside
  Home, the app opened your profile's newest post: right for a memory shared from Memories, but a
  post in a group, on a Page or on a friend's profile isn't on your profile, so it opened an older
  post of yours. It now does that only for a composer opened from Memories or your own profile;
  elsewhere Facebook goes back to the page you posted on, as it always did.
- **"Your story is posted" is said once.** It came back each time Android created the app's screen
  again (a font size or language change), for as long as the app ran; so did Home's reload for
  the stories row.
- Found by the audit (2026-11-12). Covered by `OpenNewPostJsTest` and `ShareIntoFacebookTest`.

## Remove ads can be checked

- **Ads removed, counted.** The feed's ads are found by one sign, the grey of their label, and
  the account the daily checks run on is never shown ads (issue 159): had Facebook changed that
  grey, Remove ads would have stopped working on the feed with nothing failing. The app now
  counts each ad it hides, feed and reels apart, since it started: **Ads removed** in developer
  options (tap the version at the bottom of Settings seven times), and `Ads hidden: feed N, reels
  M` under `Astryxbook` in the log. On a phone whose feed has ads, a count above 0 says they are
  still found; 0 with ads on screen says the sign changed. Read on the owner's phone (v1.46.0,
  2026-11-13): feed 90, reels 6, so the grey still finds them and no second sign was added. The
  feed's 90 was too high, and grew with nobody scrolling: see Small fixes from the audit.
- `adblock.js` tells the app of each ad the first time it hides it (AstryxPage `adHidden`; the
  post is hidden again on every page change, as before, and counted once). Its unused
  `processedAds` set went.
- Found by the audit (2026-11-12). Covered by `FeedPostJsTest`, `ReelAdsJsTest`,
  `PageBridgeTest` and `PagesAndSettingsTest`; the row in Settings was checked by eye on the
  emulator (it's below the fold, and the tests have no scroll for the app's own screens).

## One media-viewer helper

- `copy_to_clipboard.js` began as a copy of `download_content.js`, and the two had drifted: the
  same viewer selectors, container lookup, fallback picture, button and page watch, written
  twice (826 lines). What they share is now `media_viewer.js` (549 lines for the three), run
  before both when either setting is on. Nothing changes for the user: same buttons, same
  places, same picture taken. `download_content.js` no longer hides Facebook's "Open app"
  buttons itself (`scripts.js` does, with or without Download on), and both scripts' unused
  debug switch and re-entry guard went.
- Found by the audit (2026-11-12). `MediaDownloadJsTest` got tests first, passing before and
  after: a photo copied, smaller images found largest first, a background image as the last
  resort (download and copy), and both buttons showing on a highlight and not on a Page's
  Photos tab. `ReelsBarJsTest` kept as it was. Live: `aPhotoPage_showsTheDownloadAndCopyButtons`
  (the Copy button added to it) and `aReelsDownloadButton_savesTheWholeVideoToDownloads`.

## Small fixes from the audit

- **The lock-screen player plays Facebook's media servers only.** It took any https address
  the page named for a video's sound; now only one on `fbcdn.net` (`isHandoffEligible`).
- **A share given up leaves no copies.** A share that timed out, or whose creator closed with
  files still waiting, left their copies in the app's cache until the next share or Log out.
  The copies no page took now go with it (`ShareMediaQueue.clear`); one a page took still
  goes when that page is through (`endShare`).
- **Less work on each page change.** `adblock.js` leaves an ad it hid whole alone (it hid it
  again on every change), hiding it again only when another of its rows comes;
  `feed_posting.js` forgets a socket once it closes (it kept every one for the page's life);
  and a page script is read from the APK once for the process (`pageScript`), where some ten
  effects read theirs from storage, on the main thread, on every page.
- **Ads removed counts an ad once.** Facebook draws an ad's post again while it sits in the feed;
  the app hid it again each time (so it stayed out of sight) and v1.46.0 counted every hide: on
  the owner's phone the feed's count climbed by itself, to 90 within minutes. A post is now
  counted once. A few ads counted before any scrolling is expected: the feed loads some thirty
  posts ahead by itself.
- **Release signing.** The keystore's passwords reach `apksigner` through the environment, not
  its command line; `ci.yml` asks for read-only access to the repository.
- Two of the audit's small findings needed no change. The once-a-second gear placement doesn't
  measure every span (only one that is a Back icon; on the feed it stops before looking), and
  `removeDistr` stays on every page: nothing was found for it to remove on logged-in pages, but
  a login approval or "save your login" screen couldn't be checked, and it tidies those.
- Found by the audit (2026-11-12). Covered by `LockScreenHandoffTest`, `ShareMediaTest`,
  `BundledScriptsTest`, `FeedPostJsTest` (an ad hidden whole left alone, a late row hidden, an ad
  drawn again hidden again and counted once) and
  `FeedPostingJsTest` (a closed socket forgotten). No new live checks: the live checks already
  run every page script through the app (`pageScript`), `removeAds_hidesTheFeedsAds` and the
  composer check cover `adblock.js` and `feed_posting.js` on Facebook's pages, and the rest
  doesn't depend on Facebook's page. The signing change first runs in this change's own
  release.

## Daily check: a stale lock and a hung run

- **A lock left behind no longer skips the daily check for good.** A run Windows ended at its
  2-hour limit, or a shutdown mid-run, leaves `running.lock` behind. It counted as held while
  a PowerShell process had its id, and Windows reuses ids on a PC that always runs several:
  each day the check then said "Another daily check is running: skipped" and reported nothing,
  and every session waited on an emulator nothing was using. A lock is now also stale when it
  is older than 2 h 15 min, or its process started after it was written.
- **A hung run is stopped, and reported, even when the log lost its place.** On its time limit
  the script read the last check started from logcat and threw when the log no longer had one
  ("Cannot index into a null array"), before stopping the app: the test run stayed on, and the
  next day's run waited half an hour and skipped. The app is now stopped first, the check is
  named "an unknown check" then, and logcat keeps 16 MB during the run.
- Found by the audit's second reading pass (2026-11-12). The two decisions moved to
  `tools/canary-run.ps1` (`Get-LockHolder`, `Get-HungCheck`) and were tried alone: a reused id,
  an old lock, a live lock, a gone process, the run's own lock, a lock without a time and a
  broken one; a log with and without a "started:" line. Tools only: no release.

## Words in every language

- The words the app put on Facebook's pages and its PiP window were English whatever the
  app's language: the settings gear's label for screen readers ("Astryxbook settings" or
  "Settings"), the card over a removed reel ad ("Ad Blocked / Sponsored content was removed",
  now "Ad removed"), and the PiP window's Play/Pause. "Share via…" followed the page's
  language, English or Hebrew only. All now come from the app's strings, in its 12 languages
  (`pageStrings` hands the page scripts theirs).
- The README now says that a message typed and not sent in a chat is kept in the app's own
  storage for 30 days (end-to-end encrypted chats included), or until it's sent or *Log out
  and clear data*.
- Found by the audit (2026-11-12). Covered by `PageStringsTest`, `ReelsSettingsButtonJsTest`
  (the gear's label), `ReelAdsJsTest` (the card) and `ShareViaJsTest` (new: the Share via row,
  which had no fixed-page test). No live check: the words are the app's own, not read from
  Facebook's page. The Share via row has no live check either; it was checked by hand on the
  emulator when it was added.

## Reel comments sound: long videos, stray pauses, a silent reel

- **A long video's comments no longer decode its whole sound.** The comment tap decoded the
  whole audio track: about 23 MB a minute in the page's process (a 30-minute Page video in the
  reels viewer, about 690 MB), enough for Android to end the page and reload it. A sound
  over 5 minutes now plays slice after slice, 20 s decoded at a time, the next one some seconds
  before the last ends, taking over at the same spot.
- **A pause that opens no comments stops the sound.** For 3 s after the tap any pause of the
  reel brought the sound in, and with no comments opening it played on over the paused reel
  for good; swiping to the next reel then played the first reel's sound over it.
- **A reel put back on the page isn't silent.** A reel that had played through the app's
  sound path was forgotten while off the page (its comments open again, a profile opened from
  them), and when Facebook put it back it played silently.
- Smaller: a touch on the comment button that brings no tap (a swipe that began there) now
  only fetches, and stops fetching when cancelled; a second tap no longer leaves the first
  tap's watch running.
- Found by the audit's second reading pass (RC-1 to RC-4, RC-6, RC-7; 2026-11-12). Covered by
  `ReelCommentsAudioJsTest`. Live: `aReelsComments_keepItsSoundPlaying_andBackPicksTheReelUpThere`
  (the test account's reels are short; a long Page video's comments weren't tried live).
  Not changed: RC-5 (a video playing away from the comments taken for the reel coming back),
  which needs the reel back's attributes read on a real page first.

## PiP: around focus mode

- **A box Facebook hides during PiP gets its own style back after it.** Facebook's screen code
  can hide the video's screen during PiP; the app forced it visible again but, on that one path,
  without saving its style first, so after PiP it stayed `display: block !important` for good
  (a flex box turned block, and Facebook could no longer hide it). Every path now saves first
  (one shared helper).
- **Only the video in the PiP window is marked as it.** A page finishing in PiP after the reel
  moved on (a short reel ending) ran focus mode again on the new reel, and the old one stayed
  marked too: the PiP window's Play/Pause and the lock-screen sound could take the old reel.
  The old one is now given back its style first.
- **A pause from the PiP window sticks.** Each page finishing in PiP set the keep-playing guard
  back to how PiP started, and a pause the user made from the PiP window was undone 150 ms later.
- Smaller: focus mode applied once fullscreen ends in PiP is remembered like any other (a page
  loading after it was taken for the same page), and the three places that apply focus mode
  share one script.
- Found by the audit's second reading pass (PS-1, PS-2, PS-3, PS-6, PS-D1, PS-D2; 2026-11-12).
  Covered by `PipFocusModeJsTest` and `PipKeepPlayingJsTest` (each new test failed before the
  change). Live: `aReel_keepsPlayingInPip`; a reel moving on in PiP (PS-2) wasn't tried live:
  that check doesn't wait for a reel to end.

## Story editor: after Share, and a drag with two fingers

- **Your story right after posting stays laid out.** After Share to story the creator moves to
  Facebook's stories page in the same page, and the editor's layout script went on running
  there. It found no story to lay out and took its marks off the whole page, including the
  ones the story viewer had just used to hide the Stories column and top bar: they flashed
  back several times a second, and Facebook sized the story again each time. The editor's
  script now stops when the page leaves the creator, and the viewer uses its own mark.
- **A second finger during a drag no longer leaves the sticker stuck to the next tap.** Putting
  a second finger down while dragging a sticker (to resize it), or a system gesture cancelling
  the touch, ended the drag without releasing the mouse; Facebook's editor then moved the
  sticker to wherever the next tap landed. The mouse is released where the finger last was.
- Smaller: an action button with no text (Share while it shows a spinner) no longer hides every
  row of icon buttons outside the tools.
- Found by the audit's second reading pass (SL-1, SL-2, SL-3; 2026-11-12). Covered by
  `LayerStoryViewerJsTest` and `StoryLayoutJsTest` (each new test failed before the change).
  Live: the seven story checks pass; the real case of SL-1 needs a posted story, which the
  checks never make, so it's covered by the fixed-page test only.

## Settings: Reload reachable by screen readers

- **Reload to apply can be found and pressed with TalkBack.** The button that shows once a
  page setting changes was on screen, but had no node in the accessibility tree at all, so
  TalkBack and the tests couldn't reach it. The cause was Material 3's Extended FAB in the
  overload that takes its text and icon apart (1.5.0-rc01): the same button built with its
  icon and text as its content is found and pressed. It looks the same.
- The back arrow at Settings' top said "back button" to screen readers in English whatever the
  app's language; it now says Back in the app's 12 languages.
- Found by the audit (SET-5, SET-4; 2026-11-12). Covered by
  `PagesAndSettingsTest.aPageSettingChanged_offersReload_thatScreenReadersCanFindAndPress`
  (failed before, on main's code). No live check: Settings is the app's own screen, not
  Facebook's.

## Small page-script fixes from the audit

- **Wrap text when zoomed: the keyboard no longer moves the view.** Zoomed in, tapping a comment
  box brought the keyboard, which changes the view's height; that was taken for a pinch, every
  wrapped block was fitted again and the view panned sideways, away from the box. A pinch is now
  told by the view's scale or width changing.
- **Wrap text when zoomed: text Facebook takes off the page is put back and let go.** Every
  wrapped block was held until the user zoomed out, those Facebook had removed (a feed's rows
  scrolled past) too. And text inside two wrapped blocks, joined once for each, made zooming out
  stop half-way, leaving the blocks before it narrow at full size.
- **A share's photo button answers the user again once the share is over.** A share whose
  Facebook page didn't take the photo was reported as failed while the page's next file click
  still got the shared photo for 3.5 s; and two such shares within a few seconds left the first
  one's answer in place for good, so the user's own tap on Photo got the old files instead of
  the picker.
- **A share whose files the app couldn't read says so.** It ended as if done, and nothing
  happened; it now shows the share failed.
- **A chat message can't be taken for the photo viewer.** The viewer's row (a photo between two
  arrow columns) is now also required to fill most of the window: a message row of that shape
  (avatar, picture, actions) would have made every Back only press Escape.
- **PiP:** a lock-screen hand-back whose video's play failed after it was done (Facebook pausing
  a video still loading) was done twice: the app was told twice, and a video muted before the
  lock came back unmuted. And the fullscreen change replayed after PiP now bubbles to the
  window, as the browser's own does.
- Found by the audit's second reading pass (TW-1, TW-2, TW-3, SM-2, SM-3, SM-5, LP-2, PS-4,
  PS-5; 2026-11-12). Covered by `TextWrapJsTest`, `ShareMediaJsTest`, `LayerPhotoViewerJsTest`,
  `PipHandoffJsTest` and `PipFocusModeJsTest`: each of the 9 new tests failed on the old
  scripts. Live: the whole suite with the chat, `aPhotoInAChat_fillsTheLayersViewer_andBackClosesIt`
  among it (the real viewer still counts as one), and the share and text-wrap checks. The
  keyboard case, two shares in a row, unreadable files and the PiP hand-back can't be made to
  happen on Facebook's page by a check; the hand-back needs a lock screen.
- Not changed, from the same list: SM-1 (the next story file while one still uploads) needs a
  story posted to prove, RC-5 a reel's way back read on a real page, and LP-1 (the photo
  viewer's work on each page change) is to be measured first.

## Settings: blocked notifications and dialogs that scroll

- **Facebook notifications says when Android blocks them.** With the setting on and the app's
  notifications off in Android (the permission withdrawn, or never given to settings imported
  from another phone), the worker ran and every notification was dropped while the row looked as
  usual. The row now says "Notifications are off for Astryxbook in Android's settings"; a tap asks
  for the permission (or opens the app's notification settings), and the row is checked again
  each time the app comes back.
- **The choice dialogs scroll.** At Android's largest font size in a short window (split screen),
  App lock's last choice ran off its dialog with no way to reach it (seen on the emulator); the
  other choice dialogs and Customize feed had the same layout. They now share one dialog box
  that scrolls.
- Smaller: a stored PiP ratio with a side that isn't positive ("4:0") falls back to 4:7, as its
  comment promised (Android throws on it; the presets and import never store one), and the
  settings rows use the same label functions as their dialogs instead of building the same maps.
- Found by the audit's second reading pass (SET-2, SET-3, SET-4; 2026-11-12). Covered by
  `SettingsDialogsTest` (new: the App lock dialog's last choice reached by scrolling, which failed
  before; the notifications row blocked and allowed) and `PipRatioTest`. Checked by hand on the
  emulator: the setting on, the permission withdrawn, the row's warning, a tap, Allow, the usual
  text again. No live check: Settings is the app's own screen, not Facebook's.
- Not changed: `SettingsViewModel` reads the settings with `runBlocking` when it's created, and
  repeats one `stateIn` block and one setter per setting. It's upstream's file, and a rewrite
  would conflict with every upstream merge; the read is one small file, not shown to be slow.

## Tools and workflows: small fixes from the audit

- **The daily check says when it couldn't report.** A failed GitHub report (gh logged out, no
  network) went unseen: `canary-issue.sh`'s exit code was dropped, so no issue said anything and
  the run looked fine. It now fails the report step, writes why to the run's log and ends the
  run with exit code 2, shown as the scheduled task's Last Run Result.
- **The daily check stops only the emulator it started.** `Stop-Emulator` waited for and then
  stopped every `qemu-system-*` process, so a second emulator open at the time was stopped too.
  It now stops the one this run started (`Select-OurQemu` in `tools/emulator.ps1` matches
  `qemu-system-*` processes whose PID is in `$Ids` or — when `$Ids` is non-empty — not in
  `$Before`, catching processes spawned after the startup PID snapshot while leaving pre-existing
  emulators alone; covered by Pester tests in `tools/emulator.Tests.ps1`).
- **The daily check's emulator ends with the run, however the run ends.** Its stop runs in the
  script's `finally`, which a run Windows ends never reaches: on 2026-11-30 the PC was in standby
  when the run started, the run stalled, the scheduled task's 2-hour limit ended it at 11:09, and
  the emulator ran on until the PC woke. The emulator's launcher and qemu now go in a Windows job
  that ends them when the run's PowerShell process ends (`Add-ToRunJob` in `tools/emulator.ps1`),
  and the checks' 60 minutes are read from the clock, not from one long wait whose timeout can
  leave out time in standby. Covered by a Pester test (a process given to it ends when the
  PowerShell that gave it is killed); tried with the real emulator: its PowerShell killed, qemu
  was gone 5 s later, and the next cold start booted. No live check: it's the PC's tooling.
- **The daily check runs main's newest script, whatever branch is checked out.** The scheduled
  task ran `tools/canary.ps1` from the main checkout, so a fix merged to main (the one above) didn't
  run while another branch was checked out there. It now runs the copy in the check's own worktree
  (`../astryx-canary`) with `-FromMain`, which first moves that worktree to the newest
  `origin/main` and then runs its copy in the same PowerShell process (`Update-CanaryWorktree` in
  `tools/canary-run.ps1`, also used for the build; `schedule-canary.ps1` registers it that way).
  Tried on a scratch repository with its fetch faked: run from a checkout, and from the worktree's
  own copy replaced as it ran, main's copy ran with the same parameters and its exit code came
  back; with the fetch failing, the copy already there ran. No live check: it's the PC's tooling.
- **A run with a gap after runs with none reports again.** Each run's gaps go in a file, empty for
  a run with none; the "parts unchecked" step read an empty one as `$null` and called `.Contains`
  on it, so the first run with a gap after such runs failed its GitHub report (2026-12-01, after
  closing the failure issue; the task ended with code 2). The step is now `Get-Repeated` in
  `tools/canary-run.ps1`, given each file's text as a string, with Pester tests in
  `tools/canary-run.Tests.ps1`; replayed on that run's gap files, it found no long gaps.
- **A daily check whose emulator never came up stops it.** The run recorded the emulator's qemu
  only once adb listed the emulator, so a boot that never got that far (the 4:33 rerun of
  2026-12-11, the PC in standby) left nothing to stop, and its qemu ran on after the run (so it
  wasn't in the run's Windows job either: likely started before the launcher was tied to it). `canary.ps1`
  now records the qemu, and ties it to the job, as soon as it shows while it waits for the boot,
  and `Stop-Emulator` (`tools/emulator.ps1`) stops it at once when there's no serial to ask (a
  Pester test in `tools/emulator.Tests.ps1`, which fails without the fix). No live check: it's the
  PC's tooling.
- **`Stop-Emulator` no longer fails when its emulator is already gone.** With no qemu left,
  `Get-Process` gives a single null, which passed `Select-OurQemu`'s "not running before" sweep, and
  `Stop-Process` failed on it ("Cannot bind argument to parameter 'InputObject' because it is null",
  seen 2026-12-11 after `emu kill` had stopped the emulator); the daily check's cleanup runs the same
  code. Null candidates are skipped. Testing: a Pester test in `tools/emulator.Tests.ps1` (no qemu
  left: a plain null and an empty `Get-Process`), which fails without the fix. No live check: it's
  the PC's tooling, not the app; every daily run ends through it.
- **The daily check runs at the day's first unlock instead of 4:00.** Both 4:00 attempts failed on
  2026-12-11 (the run, then a by-hand rerun at 4:33): after hours of the PC's night-time Modern
  Standby the emulator was starved (Android's own apps froze and the app never started; the
  rerun's emulator never came up in its 6 minutes), where a daytime run in standby had passed
  (12-08). The task (`tools/schedule-canary.ps1`) now starts at every logon and unlock and at 11:30,
  and `canary.ps1 -Daily` runs at the first of them from 4:00 on (`$DailyFrom`; a late night's
  unlock leaves it for the morning), or at 11:30 on a day without one (`$DailyFallback`, both in
  `tools/canary-run.ps1`). Once started it runs on with the PC locked. The task no longer passes
  `-NotBefore`: the script reads `$DailyFrom` from main's copy as it runs. No live check: it's the
  PC's tooling.
- **The daily check runs its checks again when the app never started.** The first 4:00 run
  (2026-12-11) cold-booted the emulator with the PC in Modern Standby: for a minute after boot
  Android's own apps froze (Play services, the phone app, the media provider: ANRs, killed), and the
  debug app's process "failed to attach", so no check ran and the issue said only that. When the
  test runner says so (`Test-AttachFailed` in `tools/canary-run.ps1`, Pester tests in
  `tools/canary-run.Tests.ps1`), `canary.ps1` waits two minutes and runs the checks once more, with a
  `[attach]` note (3 runs in a row open the "workarounds" issue). No live check: it's the PC's
  tooling.
- **The daily check runs at 4:00, so its result is in by morning.** The task
  (`tools/schedule-canary.ps1`, default `-At 04:00`) and `canary.ps1 -Daily` (`-NotBefore 04:00`)
  start the run at 4:00 instead of 11:30, with the PC asleep as it usually is then (Modern Standby
  keeps the network; see below), and no longer in the middle of the day's work on the emulator. A PC switched off at
  4:00 still runs it at the next logon. The time is set once, `$DailyAt` in `tools/canary-run.ps1`,
  with the other values the two scripts each wrote out (the task's name, the check's worktree and
  log folder); the GitHub repository and the debug app's package, written out in four `tools/`
  scripts, are `$ghRepo` and `$debugApp` in `tools/emulator.ps1`. No live check: it's the PC's
  tooling.
- **The daily check runs at 11:30 with the PC locked or asleep, as it did in November.** Waiting
  for an unlock (below) skipped any day the user was away from the PC, and the failures that had
  pointed at Modern Standby weren't standby's: the 2026-12-04 to -07 runs failed because the debug app
  was logged out, and a run on 2026-12-08 was stopped by the emulator's Play Store updating Android
  System WebView. In November the 9:00 runs started with the laptop in standby nearly every day and
  passed in 10-15 minutes, and on 2026-12-08 a run done wholly in standby passed all 60 checks in 13
  minutes. So `canary.ps1 -Daily` runs from 11:30 whether the PC is locked or not
  (`Get-DailySkipReason`), and it no longer asks Windows to keep the PC or its screen awake. A failed
  run's issue still says how long the PC was in standby, as a fact, not as the likely cause. No live
  check: it's the PC's tooling.
- **The daily check runs from 11:30, at the first unlock after it if the PC is away.** The task's
  9:00 wake never came on this Modern Standby laptop (2026-12-04, -05 and -07: Windows woke it for
  a second at 9:46, the run started then and ran asleep). The task (`tools/schedule-canary.ps1`,
  default `-At 11:30`, no wake) now starts at its time and at every logon and unlock, and
  `canary.ps1 -Daily` runs once a day, from 11:30 on, only with the PC unlocked
  (`Get-DailySkipReason` in `tools/canary-run.ps1`, Pester tests in `tools/canary-run.Tests.ps1`);
  a start it skips ends at once, its reason in `last-daily-skip.txt`. A day skipped for a busy
  emulator is tried again at the next unlock. No live check: it's the PC's tooling.
- **The daily check keeps the screen on too, and says in one line when the emulator is logged
  out.** On 2026-12-03 the PC was awake when the run started at 9:00 and went into Modern Standby at
  9:10 for "Idle Timeout" while the run held its system-required request: on a Modern Standby PC
  the screen's idle timeout sleeps it anyway. `canary.ps1` now holds a display request as well
  (`ES_DISPLAY_REQUIRED`). From 2026-12-04 every run failed all its checks at setup, "Not logged in
  to Facebook": the emulator had been wiped (its data, its `logged_in` snapshot and its PIN gone),
  and each day's issue listed every check. `Get-ChecksFailure` (`tools/canary-run.ps1`, Pester
  tests in `tools/canary-run.Tests.ps1`) now gives one line for that, saying to log in again. No
  live check: it's the PC's tooling.
- **The daily check wakes the PC and keeps it awake, and says when a run slept anyway.** The
  2026-12-02 run started at 9:00 with the PC in Modern Standby (8:54 to 10:40): the emulator ran
  starved (the checks took 34 minutes, not the usual 11-13; Android logged 505 slow operations, not
  about 25) and five timing-dependent checks failed (issue 254). Run again with the PC awake, the
  same five passed in 73 s. The task now wakes the PC (`-WakeToRun`; Allow wake timers is on for AC
  power), `canary.ps1` holds a system-required power request until it ends
  (`SetThreadExecutionState`), and a failed run's issue says first how many of its minutes the PC
  spent in standby (`Get-StandbyMinutes` in `tools/canary-run.ps1`, from Windows's Kernel-Power
  506/507 events; Pester tests in `tools/canary-run.Tests.ps1`). Replayed on the PC's events, it
  gave 39 minutes for that run. A closed lid still puts the PC in standby. No live check: it's the
  PC's tooling.
- **The local emulator no longer writes or backs its RAM with a 4 GB snapshot file.** It is always
  cold-booted (`-no-snapshot-load`), yet the emulator wrote its `default_boot` snapshot at every exit
  (4.1 GB in the AVD folder, 2026-11-14) and, with `-no-snapshot-save` alone, still kept the guest's
  RAM in `snapshots\default_boot\ram.img` (4 GB, no `snapshot.pb`) for as long as it ran, which is
  most of the day. The daily check now starts it with `-no-snapshot-save -feature
  -QuickbootFileBacked`, and by hand the same flags are used (`emulator -avd astryx_api36
  -no-snapshot-load -no-snapshot-save -feature -QuickbootFileBacked`). Tried on the emulator
  (2026-11-14): two cold starts, each booted in 28 s, with no `default_boot` made, the `logged_in`
  snapshot and the data image untouched, the debug app still logged in (the feed showed), and
  `HideGroupsJsTest` passing; the AVD folder stayed at 21.3 GB (25.3 GB with the file). Not tried
  through `canary.ps1`'s headless start itself. A `default_boot` an older start left can be deleted by
  hand with the emulator stopped. Tools and docs only, no release; CI's AVD cache is a different
  matter and is unchanged (a `-no-snapshot-save` try there once broke a PiP test).
- `renew-fb-cookies.ps1` needs PowerShell 7 and now says so (`#requires -Version 7`): Windows
  PowerShell 5.1 split the quoted Python it passes to `python -c`, and the syntax error was
  reported as Python missing.
- **Download stats never commits a partial week, nor a second snapshot the same day.** Without
  `pipefail`, a failed page of the releases call still appended the rows read before it as that
  week's snapshot; a second run the same day (by hand) appended the same date again. The
  releases call is now one script both stats workflows use (`release-downloads.sh`, failing on
  any failed page), read whole before anything is written, and so is their commit step
  (`commit-stats.sh`).
- **The coverage report fails its run when it can't be made.** Every step was
  `continue-on-error`, so a broken report task left green runs with no report. Only the download
  of the test parts' coverage data still may fail (a run can have none).
- Found by the audit's second reading pass (T-3, T-4, T-5, W-1, W-2, W-3; 2026-11-12). Checked by
  hand: `canary-issue.sh` with a bad token exits 1 (and was ignored); Windows PowerShell 5.1 now
  refuses `renew-fb-cookies.ps1` at once; the stats step run against a copy of the `stats` branch
  appended one snapshot, skipped a second the same day, and wrote nothing when the call failed.
  Repo tooling only: no app change, no release.

## App lock: dialogs closed when it locks

- **A dialog open when the app locks no longer shows over the lock screen.** The "open this in
  another app?" dialog and the choice of where a file comes from (camera or files) have their
  own windows, above the app's lock screen. Left open when the user left the app, they showed
  over the lock screen once the system's unlock prompt was cancelled, and still worked: the other
  app opened, or the camera or picker filled the page behind the lock. They now close when the
  app locks, as Settings already did; the file request is answered as dismissed, so the page's
  next one comes. (`LocalAppLocked`, provided by MainActivity.)
- Found by the audit's first pass (left open there; step 22 of the plan, 2026-11-14). Covered by
  `AppLockTest` (two new tests: a link dialog and the file choice, each open when the app locks;
  both failed before). They need the emulator's screen lock PIN (`-e pin`), as the other lock
  tests do. No live check: the dialogs are the app's own, not Facebook's.

## Daily check: its issues carry one label

- **Every "Daily Facebook check" issue has the label `daily-facebook-check`**, so they can be
  listed together (`label:"daily-facebook-check"`): the "Daily Facebook check failed" issues and
  the "parts unchecked" one, from the PC's scheduled task (`tools/canary.ps1`) and from
  `facebook-canary.yml` alike. The callers set `ISSUE_LABEL`; `canary-issue.sh` puts it on an issue
  it opens and on an open one it comments on or edits. The release run's "Release run failed"
  issue sets none and gets none. The 20 issues opened so far (open and closed) were labelled by
  hand. Checked with a stand-in `gh` on `PATH` that logs its arguments (open or no open issue,
  each action, with and without the label); no issue was created. Repo tooling only: no app
  change, no release.

## Story editor and reel creator: one copy of each helper

- No change in what the app does. `story_layout.js` builds its two Done buttons with one helper
  and replays a finger's drag through its one mouse-event builder (the drag's own copy is gone);
  the viewport rewrite it shared, as a copy, with `share_media.js` is one script now,
  `viewport_meta.js`, run before both. The reel creator's layout (`fitReelPage`, named
  `fitStoryPage` though only the reel share used it) is installed once a page: a share run again
  on the same page added another timer and observer each time.
- Found by the audit's second reading pass (SL-D, SM-4; 2026-11-12). Covered by
  `StoryLayoutJsTest`, `LayerStoryViewerJsTest` and `ShareMediaJsTest` (they run
  `viewport_meta.js` first, as the app does), and the whole live suite with the chat.

## Daily check: a failed run keeps the device's log

- The 2026-11-16 daily check ended "Process crashed" two minutes in, before any check ran, and
  nothing said why: the run stops the emulator it started, and the device's log went with it. A
  failed run now saves it first, next to the run's own log (`<date>.device.txt`), and the issue
  names it. It's the same set of lines CI keeps for a failed part (the app's and the test
  runner's, and why a process ended), now one script both use (`.github/scripts/device-log.sh`).
  The whole live suite run again that evening passed 49 of 49, the copy-text check that failed on
  11-15 included. Tools only, no release.

## No emoji font from Google Play services

- **The app no longer depends on Google Play services at start.** `androidx.emoji2`, which Compose
  brings in, loaded an emoji font through Play services' `FontsProvider` as the app started, and
  Android kills an app that holds a provider whose process dies: when Play services hung in those
  first seconds, the app went with it ("depends on provider … FontsProvider in dying proc
  com.google.android.gms.persistent"). Seen three times in three days on CI's emulator (PRs 211
  and 217, 2026-11-14 and 11-16), and possibly the 11-16 daily check that crashed right after a
  cold boot. EmojiCompat's startup step is removed in the manifest: emoji in the app's own
  screens (Settings, dialogs) use the phone's own emoji font, and the newest emoji may show as a
  box on older Android versions. Facebook's pages are unaffected.
- Covered by `StartupInitializersTest` (EmojiCompat's initializer absent, WorkManager's still
  there). No live check: it's the app's own start, not Facebook's page.

## Tests: screen reads see the app's own dialogs under Android's

- CI's emulator now and then shows Android's "isn't responding" dialog for the launcher. With the
  launcher still hung, the dialog comes back right after the harness presses its Wait, and the
  harness then read only the active window: the app's camera-or-files choice under it went unseen,
  and `AttachFromCameraTest` failed twice at the same step (main's release run for PR 207 and PR
  218's CI). Screen reads now also look at every window of the app's, and after Wait the harness
  waits for one of them (not only the activity's) to be the active window. Shell commands from the
  tests go through one `AppHarness.shell` (three copies before).
- Reproduced on the API 34 Google APIs emulator (rooted, CI's image) with the launcher frozen
  (`kill -STOP`): reading the open choice once a second for 30 s, main's harness saw it 4 times,
  the changed one 30 times, with the dialog raised twice meanwhile. No test for it in the suite:
  raising the dialog needs root, which CI's runs don't have. Test code only, no release.

## Known limitations

- The first PiP window after the app opens is Android's default size, too small for its controls:
  a tap enlarges it while they show, then it shrinks back (Android's own PiP, seen on Android 16
  and 17). Android keeps a bigger size for the next videos. Apps can only set the window's aspect
  ratio, not its size; a double tap or a pinch makes the first one bigger.
- A PiP window can't grow past Android's largest PiP size: its longest side is about the screen's
  width less the margins (978 pixels on a 1080-pixel-wide phone, every app alike). A portrait reel's
  window (4:7) stops at about half the screen's width (557x974); pinched further, it springs back
  to that when the fingers lift. A wider *PiP portrait ratio* in Settings (3:4) allows a wider
  window, cropping more of the reel.
- Songs for the photo come only with Facebook in English: the app reads the English form of
  Facebook's description ("May be an image of ..."). A photo Facebook doesn't describe within 90 s of
  its upload gets none.
- Shared videos can only go to a story: m.facebook.com's post composer takes photos only. Several
  items shared to a story are offered one story at a time; Facebook's web story creator takes a
  single photo or video per story.
- On Reels specifically, Facebook's own web player can re-pause a video
  shortly after it's resumed from the PiP overlay's Play button. Facebook's
  player enforces which single video is allowed to play at a time on its own
  side, independent of anything this app does, so this isn't something we
  can override from here.
- Opening a video from the feed wall via Facebook's own tap-to-fullscreen
  viewer (as opposed to a Reel, or a video playing inline in the feed) can
  show a black PiP window: Facebook's own screen-navigation system hides an
  ancestor of the video (`display:none`) when the app backgrounds, treating
  it the same as the user leaving that screen. Forcing that ancestor back to
  a renderable display works only briefly - the video shows correctly for a
  moment, then goes black again, most likely because Facebook replaces the
  element with a fresh DOM node during its own teardown rather than mutating
  the one we're holding onto, which a style/class-attribute-watching
  `MutationObserver` can't catch. Chasing DOM node replacement itself would
  mean broad `childList`/subtree observation and re-running detection on
  every hit, with no guarantee of actually winning against Facebook's own
  process - not attempted, for the same reason as the Reels re-pause above.
  Reels playing from the Reels tab, and videos playing inline in the feed
  wall, are unaffected. Real fullscreen (Facebook's fullscreen button on a
  landscape video, see WebView above) is unaffected too: its PiP shows the
  video.
- On large screens (tablets, which still rotate freely, see Default
  behavior changes) Facebook's mobile site handles a real landscape page
  badly: rotating while watching Reels makes it skip to another video and
  switch to `/watch/`, and leaving fullscreen in landscape leaves its viewer
  showing an oversized still frame instead of the video (both also happen
  in Chrome on m.facebook.com). Phones avoid both by staying portrait.
- When a reel or fullscreen video ends, Facebook moves on by itself: in PiP
  the window can go empty (the finished video collapsed, or the page went
  back to the feed), and a fullscreen video auto-advances and leaves
  fullscreen.
- After lock-screen audio hands back on unlock, the page video is told to
  resume, but on Reels Facebook can pause it again right away (the same
  re-pause behavior as the first item).
- Lock-screen audio plays Facebook's signed video URL directly, and those
  URLs expire. If one expires during a long lock, native playback stops
  (no refresh); on unlock the WebView video is restored at the last known
  position. A `blob:` (MSE) video is covered only when its player carries a
  `data-video-url` MP4 (the mobile site's players do), and plays that SD
  file.
- Store listing screenshots (`fastlane/metadata/.../phoneScreenshots/`)
  removed as stale; not replaced yet (need real device captures).

## Story and Feed shares: the app's own share screen

- **A photo or video shared to Your story or Feed opens the app's own share screen** first, as the
  Facebook app does, instead of Facebook's desktop story editor at phone width (its text tool hard to
  use, the keyboard over Add music, music playing on while the story posted, Facebook's "better on
  the app" sheet over it). The screen shows each shared item to swipe through, with:
  - **Text on a story's photos** (Tt): type a text, pick its colour and a box behind it, drag it into
    place and pinch it bigger or smaller; tap it to change it. The texts are drawn onto the photo
    (`StoryText`) before it goes to Facebook. Text on a video comes in a later release.
  - **The post's text** for the feed.
  - **Share to story** / **Post**: the app hands the items to Facebook's page out of sight and
    presses Facebook's own Share to story (each story in turn) or types the text and taps Post
    itself, then goes back to the app the share came from once the story or post is posting (its
    notification follows). The notification permission is asked for first, as it's the only sign
    of how the share went. If Facebook's page can't take it (2 minutes without posting, or the page
    fails), the screen says so and **Edit in Facebook** shows the page to finish there.
  - **Edit in Facebook** hands the items (texts drawn on) to Facebook's own editor or composer, as
    before, for music, stickers and the rest.
  - The close button and Back give the share up and go back to the sharing app.
- Facebook's page gets ready under the screen: a story share loads the story creator out of sight
  meanwhile (its 16 MB of text-story backgrounds skipped, `StoryBackgrounds`), so Share is quick. A
  feed share no longer starts the app on the composer: it starts on Home, whose box opens the
  composer on Share (no load of `/composer/`). The screen and its share are kept for the app's
  process, so an activity created again (font size, language) still shows it.
- The share's press is `share_media.js`'s auto mode (`window.__astryxShareAuto`): it waits until
  the page has settled with the button ready (three checks in a row; for a story, the story in the
  editor and no dialog over it), presses it, and presses once more if the page didn't take it.
  m.facebook.com's composer box is a Lexical editor, which takes typed text only in a focused page:
  the app focuses the WebView (`AstryxShare` `focus`) and the text is tried again until it's in; a
  text that doesn't go in fails the share rather than posting without it.
- **A story's music no longer plays on while it posts**: Facebook's creator plays it through an
  `<audio>` element, which `story_posting.js` mutes while Share to story is busy (unmuted when it
  ends, for a failed story's editor).
- **Add music no longer brings up the keyboard**: the music list's search box took the focus from
  the tap; `story_layout.js` takes it off as the list opens.
- Testing: `ShareIntoFacebookTest` (the screen for Story and Feed, the creator loading out of sight
  under it, Back giving the share up, the screen kept through the activity created again, Share
  handing over the photo with its text drawn on and the app going back once posting, a failure
  said); `ShareMediaJsTest` (the auto share on fake pages: Share to story pressed for each file,
  waiting for a dialog to go, failing when Share stays greyed out, the text typed and Post tapped
  once the photos show, a text that doesn't go in failing without posting, a share that isn't auto
  pressing nothing); `StoryPostingJsTest` (the page's media muted while posting and unmuted after);
  `StoryLayoutJsTest` (the music list's search box let go as the list opens, kept when tapped after);
  `StoryTextTest` and `StoryTextRenderTest` (the text's place and size at any photo size, drawn
  onto a real photo, a big one kept within the story size); live checks below. In every test and
  live check the auto share runs with `ShareMediaQueue.noPress` (`window.__astryxShareNoPress`),
  checked in the page's script before Share: it finds the button and presses nothing.

## Daily check: an emulator that dies mid-run

- When the emulator died a few checks into a run (2026-11-17), the run never ended: the failed
  run's device log is read with `adb logcat`, which waits for a device that's gone ("- waiting for
  device -"), so the run held its lock for 4.5 hours, until stopped by hand. Its 60-minute limit
  (`-ChecksMinutes`) didn't help, as the checks themselves had ended. Run by the scheduled task, it
  would have been ended at 2 hours with no report. Now the run asks adb whether the emulator is still
  there (`Test-Emulator`, `adb get-state`, which answers at once) before each read of its log, and
  reports "The emulator stopped during the checks: the ones after it never ran", with any failures
  before it. Tried by killing the emulator's qemu a few seconds into a run: it ended 13 s later,
  reported, and released its lock. Tools only, no release.

## Your story in the stories row after posting

- **A posted story shows in Home's stories row without a manual refresh.** The row gets a new story
  some 30 s after it's posted, so Home was reloaded once, then, if it was at its top. Two cases
  missed it (the phone, 2026-11-17): with the app away at that moment (the share screen's Share sends
  it back to the app the share came from) Home was never reloaded, and 30 s wasn't always enough.
  Now the reload waits until the app is on screen again (within 15 minutes of posting), and Home is
  reloaded again every 20 s, up to five times, while its row still lacks the user's own card
  (labelled "View your story", read on the emulator 2026-11-17 with a test story seen by nobody,
  deleted right after). With Facebook in another language that label is unknown: two reloads.
  Home scrolled down is never reloaded.
- **Still missing on the phone with v1.50.1** (2026-11-24): the first look at Home, 30 s after the
  story, ended everything when the app wasn't on Home then, or Home was scrolled down (as when the
  app comes back on another page after the share). Now it looks again every 20 s, within the same
  15 minutes, until Home is at its top, and logs each look (`Posting: stories row …` under
  `Astryxbook`: `shown`, `reloaded`, `blind`, `away` or `not on Home`), for a phone where the row
  still lacks the story.
- Also found then: tapping that card in the row, or the app's View on "Your story is posted", opened
  National Geographic's story, the next one in the row; only Facebook's desktop Stories list opened
  the test story. The app doesn't touch a tap on a story card, so it looks like Facebook's viewer
  moving on when it can't show the story asked for, which may also be why a story reply in a chat
  opened another story (reported 2026-11-16). Not changed; to be checked in Chrome the next time it
  happens (Facebook behaviour, not ours).
- Testing: `StoriesRowJsTest` (the row with your story left as it is, without it Home reloaded, a
  row in another language reloaded blind, Home scrolled down left where it is);
  `ShareIntoFacebookTest` (a story posted with the app away: Home reloaded once it's back, not
  before; posted with the main view elsewhere: Home reloaded once the user is there). Live: `createStoryOnHome_opensTheStoryCreator` also checks the Create story card's English
  label, by which the script tells an English row; the user's own card can't be checked live without
  posting a story. The waits around `evaluateJavascript` are one helper now (`evaluated`, also used
  by the Messages layer's two).

- 2026-12-31: **A posted story is no longer said not to be.** Ofir's phone (v1.68.0) showed "Posting your
  story…" for a long time, then "Your story wasn't posted: the app was closed while posting it", with the
  story up on Facebook. Only `/stories` counted as posted; Facebook has also gone Home and to the story's
  own page with one. All three count now, in-page or by a full load (`StoryPage`, `MessagesLayer`'s
  `storyPageChanged`). When the creator goes while a story is still posting, the app can't know: the
  notification says "Couldn't tell whether your story was posted. Tap to check.", and the tap opens the
  user's stories. The log (`Astryxbook`) now says which kind of page the posting went to, how the creator
  went (the app closed, swiped away, a link, a lost renderer, …) and, at the next start on Android 11 and
  later, how the app's last processes ended and whether something was posting (`LastExits.kt`); never an
  address or an id. Which page Ofir's story went to isn't known.
  Files: `MessagesDesktop.kt`, `MessagesLayer.kt`, `MessagesLayerState.kt`, `PostingService.kt`,
  `LastExits.kt`, `MaterialbookWV.kt`, `MainActivity.kt`, `extra_strings.xml` in every language. Decision:
  `docs/decisions/0014-story-posted-pages-and-honest-notice.md`.
  Testing: the unit tests `MessagesDesktopTest` (which pages count), `PostingTest` (the notification and
  its tap; the process's end in the log) and `MessagesLayerStateTest` (why the layer went);
  `ShareIntoFacebookTest` (`aStoryPosted_whosePageGoesHome_isPosted`, `…GoesToItsOwnPage…`, `…LoadsHome…`,
  `aStoryCreatorClosedWhilePosting_saysItCantTell`). No live check of its own: only a real story posted
  shows where Facebook goes, and the day's story (`postTheDaysStory`) checks that it's seen as posted.

## Share screen: alternative text and the AI label

- **A story's photos can get an alternative text, and the story Facebook's AI label, on the app's
  share screen** (the ALT button and the sparkle toggle beside the text tool). Before Share (or Edit
  in Facebook) the app puts them into Facebook's editor: the text as a custom alternative text in
  its Alternative text panel, and the AI label through the editor's switch, which the app's layout
  hides. Facebook shows the Alternative text tool greyed out while the photo is processed, so the app
  waits for it (`share_media.js` `storyExtras`, read on the emulator 2026-11-18). A native music
  picker follows in a later release.
- Testing: `ShareMediaJsTest` (a fake editor with the tools, the Alternative text panel and the
  switch: both put in before Share, and for a share that isn't auto, with nothing pressed);
  `ShareIntoFacebookTest` (the share screen's alternative text, trimmed, under the drawn photo's name,
  and the AI label reach the queue). Live: `aStoryFromTheShareScreen_withItsText_findsFacebooksShareToStory`
  also sets both on the share screen and checks Facebook's real editor took them: the switch on, and
  the custom text in the Alternative text panel when it's opened again (nothing posted).

## Settings: the share screen can be turned off

- **Settings, Sharing, Share screen** (on by default): turned off, photos shared to Your story or
  Feed go straight to Facebook's own story editor and composer, as before v1.47.0, for when a change
  on Facebook's side breaks the app's share screen. The setting is backed up with the others.
- Testing: `ShareIntoFacebookTest` (with it off, a story share opens Facebook's creator at once,
  with no share screen). No live check of its own: it changes only which of the app's flows a share
  takes; both flows have their live checks.
## Share screen: music for a story

- **A story's photo can get music on the app's share screen** (♪, a story of one photo): Facebook's
  For you songs and a search, each with its cover, title and artist, a ▶ preview, then the chosen
  song's clip, Remove and Done. The song shows
  above the preview; its sticker stays off the story, as for a song added in Facebook's editor
  (`story_layout.js` hides it, so it isn't drawn on the posted story), so there's no lyrics style. Facebook's own music panel does
  the work out of sight (the photo goes to its editor first, so the texts on it can't change until
  the music is removed); previews play there, so the start chosen is heard. Share then presses
  Facebook's Share to story, as for any story from the screen.
- **What plays is shown** (v1.50.0 had nothing on screen for it, and its start slider read as a progress
  bar that didn't move): the previewing song's row is marked, its button turns Pause, and a bar
  under it moves with the preview; the chosen song has a Pause / Play button with the time playing,
  and the whole song as a bar with its 15-second clip highlighted and a line where it plays. The clip
  is dragged (or the song tapped) to where it should start; while Facebook moves it the picker says
  "Moving the start to m:ss…", then "Starts at m:ss" as Facebook took it, or that it couldn't move.
  A chosen song shows where Facebook started it (not always at 0:00). Each move is logged
  (`Music start:` under `Astryxbook`), for a phone where it doesn't move.
- How (`story_music.js`, `StoryMusic`, `MusicPicker`; read on the emulator 2026-11-18): the songs
  come from the panel's own answers (its GraphQL `StoriesCreateMusicSelectorMainPageQuery`, read by
  a wrap of the page's XMLHttpRequest at document start, as the For you list loads with the
  creator); a search is typed into its box (in a focused page: the creator stays under the share
  screen, shown, for it) and Enter; a song is chosen by its row. The clip start is the scroll of
  Facebook's waveform strip, which only real input moves (a script's scroll is put back, script-made
  mouse events are ignored): the app moves it with real finger drags (held still before lifting, or
  the strip flings on), then presses the bar's Pause and Play, after which Facebook plays from the
  start it took, and the app reads it there. The strip is the whole song (its scroll over its width
  is the start's share of the song). What plays is read every 0.4 s (`playback()`, without focusing
  the page, which would take the focus from the picker's search box): a preview plays in an Audio
  outside the page, found by a wrap of `HTMLMediaElement.play`, the chosen song's clip in the page's
  `<audio>`, looping over 15 s.
- Share to story isn't held by the song sticker's icon-only style menu, which Facebook leaves on
  screen once a song is added: only a dialog with something to read holds it (`storyShareButton`).
- **A song played right after a search plays** (the live check failed now and then, 2026-12-13 and
  12-15: the preview never started). A search made before shows its songs in the picker at once,
  while Facebook's panel is still going back to its first page and searching; a ▶ tapped then
  searched again to bring the song's row in, and the two searches' Backs and typing undid each
  other. A search now holds the song's ▶ and choosing until the panel shows its songs' rows
  (`StoryMusic.search`, one at a time with `showRow`).
- Testing: `StoryMusicJsTest` (a fake creator: songs from a GraphQL answer reported by their search,
  none outside the creator, Add music pressed only once the editor shows the story, a search typed
  with Enter, a song previewed and chosen by its row, the previewing song and its Audio read, the
  strip's place and width, the replay and the start read, what plays, the bar's Pause / Play, both
  Done buttons); `StoryMusicTest` (the clip start's drags against a simulated strip: to the left for
  a later start, to the right for an earlier one, to the strip's end for one past the last clip, none
  without a strip, the preview played again once there; a chosen song's start read from the strip); `ShareMediaJsTest` (an icon-only dialog doesn't hold
  Share); `ShareIntoFacebookTest` (♪ gives the photo to the creator, under the screen, whose Back
  stays the screen's; Share then only presses, with the alt text; Remove music takes the photo back).
  Live: `aStorysMusic_fromTheShareScreen_worksFacebooksMusicPanel` goes through it all on Facebook's
  real creator: the panel opens, For you songs read (with titles, artists, covers, lengths), a
  search's songs, one previewed (read as playing), one chosen, its clip read as playing and paused
  by the picker's Pause, its start moved and taken by Facebook, Done keeping it (Add music
  greyed out) with its sticker hidden on the story, and Share to story found, never pressed. A story with music hasn't been
  posted by the checks (they never post).
- 2026-12-22: **a page call Facebook's story page never answers no longer stops the music picker.**
  The picker's calls run one at a time, and one without an answer left every later one waiting until
  the story page was opened again; calls the picker had given up on (5 s) could also run late, such
  as an earlier song chosen. Now a call holds the others up only for those 5 s, and one given up on
  before its turn is left out. Files: `StoryMusic.kt` (`runCommands`, `asked`), `MessagesLayer.kt`.
  Testing: `StoryMusicTest` (`aCallThePageNeverAnswers_doesntHoldUpTheNext`,
  `aCallNoLongerWaitedFor_isNotMadeLate`); no live check of its own, as Facebook's page can't be made
  to leave a call unanswered: the music live checks cover the calls themselves. Found in a code audit
  (2026-12-21), not seen on a phone.

## Messages layer: emoji pickers stay open

- **A reaction's "+" shows the emoji picker again**, and so does the message box's emoji button (the
  user's report, v1.50.1: "+" showed nothing). Facebook's desktop pickers focus their search box as
  they open; on a phone that brings up the keyboard, and Facebook closed the picker at once (drawn,
  then removed 0.3 s later, read on the emulator). The box a picker focuses by itself is now let go,
  so the picker stays; a tap on the box still focuses it, and the keyboard then still closes the
  picker (Facebook's; holding the page's resize events didn't keep it), so its search isn't usable:
  pick from the grid. The message box's picker was also placed below the screen's bottom (Facebook
  places it by an inline top for its desktop layout): a popup that runs off the screen is moved onto
  it. Sideways too, since 2026-12-18: the message box's emoji picker ran 31 px off the screen's left
  on a Galaxy A56 (384 CSS px wide), cutting off its search box and first column. Facebook now places
  its box by a transform and shifts the picker itself by an inline `translateX(-39px)` meant for the
  desktop's room; the picker is moved back by its own `left`, which adds to Facebook's transform
  without changing it (a dialog wider than the screen, the photo viewer, is left alone). Back closes an open popup first (Escape, as on the desktop site), then goes back as before;
  one that stays after Escape is passed over, so Back never stops on it (`layer_popups.js`,
  `messages_layer_nav.js`).
- Testing: `LayerPopupsJsTest` (a box the popup focused let go, one tapped kept, a box outside a
  popup kept, a popup below the screen moved onto it, Back's Escape and a popup that ignores it
  passed over); `MessagesLayerBackJsTest` (Back reports "popup" and presses nothing else). Live:
  `aChatsEmojiPicker_staysOpenOnTheScreen_andBackClosesIt` opens the test chat's message box picker
  by a real tap, checks it stays wholly on the screen (its left and right too, since 2026-12-18),
  and that Back closes it and keeps the chat. At the emulator's own width (411 CSS px) the picker
  may fit without the move; `LayerPopupsJsTest` covers the phone's 384 px case (a picker shifted
  past the left edge and one past the right, moved fully on, Facebook's transform kept, a dialog
  wider than the screen left alone), and the live check failed without the fix with the emulator
  set to the phone's size (`wm size 1080x2340`, `wm density 450`).
  When Back leaves the picker, it and the photo viewer's check say what Back did: the layer open
  or not, the page's Back scripts, the app's last Back line and the page (`layerBackState`).
  The reaction's "+" has no live check of its own: its bar needs a message hovered (checked by hand
  on the emulator, 2026-11-24).

## Share screen: a song for each photo of a story

- **Every photo of a story shared from another app can have its own song** (the user's choice,
  2026-11-24; v1.50.1 offered ♪ only for a story of one photo). Each photo is its own story, so ♪ and
  the song's chip work on the photo on screen; the picker is the same (Facebook's songs, previews,
  the clip's start). On Share, as each photo's story comes up in Facebook's editor, the app puts its
  song in there (found in Facebook's For you list, else searched for by its title, chosen, its clip
  moved to the start chosen, Done), then presses Share to story as before. A song that can't be put
  in stops the share before that story posts: the screen says it failed, and Edit in Facebook shows
  the editor to finish it there. A story of one photo works as before (its editor holds the song
  from the picker on, and Share only presses). Texts on a story of several photos stay editable
  after a song is chosen: each story's photo is drawn again on Share.
- How (`StoryMusic.apply`, `share_media.js` `storySong`, `ShareMediaQueue.songs`): the picker loads
  the photo on screen into Facebook's editor under the share screen (loaded again for another photo,
  whose song, if it has one, is put in again); on Share the editor is loaded anew for the first story,
  and `share_media.js` asks the app for each photo's song (AstryxShare `song`, answered `ok` or
  `failed`) before its alternative text and Share. The app stays on screen meanwhile, as it already
  did until every story was posting, so the editor can take the focus and the clip's finger drags.
- The clip's start is now read from Facebook's clip strip itself (its scroll's share of the song),
  not from where its preview played after a replay: that came out early by as long as the audio took
  to load (seconds on the emulator), and a song put in again by it moved. Drags on the strip that
  move nothing end the move only three in a row: in an editor where the song was just chosen, the
  first drag was once ignored and the song went in at 0:00.
- Testing: `StoryMusicTest` (a song in For you chosen there at its start and kept, one not there
  searched for by its title, a first drag the strip ignores made again); `ShareMediaJsTest` (each
  photo's song asked for before its own Share, only for photos with one; one that doesn't go in fails
  the share unshared); `StoryMusicJsTest` (the strip's width); `ShareIntoFacebookTest` (♪ on the
  second photo, then the first: the editor loaded again for it; Share hands the second photo's song
  along by its name, not pressing only). Live: `aStoryOfSeveralPhotos_getsAPhotosSong_inItsOwnStory`
  (two photos, a song chosen for the first on Facebook's real editor; on Share, nothing pressed, the
  editor loaded anew for the first story gets it, at the start chosen, kept with its sticker hidden,
  and Share to story is found). The second story's song needs the first posted, which the checks
  never do.

## Share screen: every photo on screen, and a question before songs go missing

- **Several shared items show as a row of thumbnails** under the one on screen (it replaces the
  small "1 of 3"): the one on screen outlined, a note mark on each photo with a song, a tap shows
  it. The user's report (2026-11-30): sharing several photos to the story, he chose a song for the
  first only; the swipe to the others wasn't seen, so their own ♪ wasn't either, and they went out
  without music.
- **Share asks first** when a story of several photos has a song on some and not others: the same
  song for all of them, a song chosen for each (the first photo without one, its picker open), or
  shared as it is.
- Testing: `NativeShareTest` (the photos asked about: none without any song, videos never, the feed
  never; the same song for all); `ShareIntoFacebookTest` (three photos, a song on the first: Share
  asks, and "Use … for all" hands the song along for every photo's story). No live check: the row
  and the question are the app's own screen, nothing of Facebook's page.

## Share screen: songs for the photo

- **The music picker lists songs for the photo** ("For this photo", above For you), as Facebook's app
  does (the user's request, 2026-12-10): a beach photo gets beach, summer and chill songs, a dog's fun
  and happy ones, one with a suitcase travel songs. Facebook's website never looks at the photo for
  its songs (its For you list is asked for with nothing about the photo, read 2026-12-10), so the app
  does it the website's way: Facebook's own description of the photo (the alt text it writes, "May be
  an image of dog and suitcase") is read as what's in it, each thing it names gives some of
  Facebook's music tags (moods and themes every song carries), and each tag's songs are asked for as
  Facebook's music panel asks for a Browse category's, taken in turn (30 at most). Nothing runs on
  the phone to look at the photo and nothing new is sent: the photo is in Facebook's editor for the
  music already, and the description is Facebook's. (An open image model on the phone was the first
  plan: about 12 MB more in the APK, now 3.9 MB.) Previewing and choosing them works as for any song.
- How (`story_music.js`, `StoryMusic`, `PhotoTags`; read on the emulator 2026-12-10): before the music
  panel opens, the editor's Alternative text panel is opened and closed again, which asks Facebook for
  the photo's description (`CometPhotoEditorAltTextAutoGeneratedTextContainerQuery`,
  `automatic_accessibility_caption`; the generated alt text stays the story's). Facebook writes it a
  while after the upload (one photo's 7 to 40 s on; another still "No photo description available."
  11 minutes on) and its page asks only once a photo, so the app sends that request again every 2 s
  (5 s in v1.59.0) for 90 s while it isn't a description yet. A tag's songs: the panel's own song request sent again
  with the tag as its `constraint` (`askTag`). Facebook's search doesn't find the library songs tags
  give, so a song for the photo is previewed or chosen from its tag's list shown in the panel
  (`showTag`): Browse's next category, opened with the tag put in its request (Facebook keeps each
  category's answer for the page, so one a tag; 15 or 16 categories). The panel keeps the pages it pushes
  (a search's results, Browse, a category) and hides all but the top one, so rows are read from the
  shown page and a search goes back to the first page first; Browse is a tab of that page out of
  search mode (the box emptied, then its Back). The picker's list keeps its first row (the title)
  under one key, so the photo's songs coming in under it show at the top instead of above it out of
  sight.
- Testing: `PhotoTagsTest` (descriptions read as what they name, a sign's words left out, Facebook's
  stand-in told from a description, tags in the scenes' order, lists taken in turn); `StoryMusicTest`
  (the photo's songs from its description's tags, a description not written yet asked for again, one
  naming nothing giving none, a song for the photo chosen from its tag's list without a search, a For
  you song while the panel shows a search); `StoryMusicJsTest` (the Alternative text panel opened,
  the description read and the panel closed by its Done, the request sent again as it was, nothing
  while the music panel is open; a tag's songs asked for with the panel's own request; Browse's next
  category given the tag, a search going back first); `MusicPickerTest` (the photo's songs come in at
  the top, and a scrolled list stays where it is; no live check: the app's own list). Live:
  `aStorysMusic_fromTheShareScreen_worksFacebooksMusicPanel` reads the photo's description from
  Facebook, asks for every tag's songs (each must give some: a tag Facebook drops fails it), and
  previews a tag's song from its list in the panel. The test photo is a drawing Facebook doesn't
  describe, so which tags a real photo gets is checked by `PhotoTagsTest` only (descriptions read from
  the feed and the editor, 2026-12-10).
- **The photo's songs are ready sooner** (the user's report, v1.59.0: up to a minute after ♪ was
  too long): a story's first photo now goes into Facebook's editor as the share screen opens, not at
  ♪, so Facebook writes its description while the user looks at the photo or adds texts, and the
  description is asked for again every 2 s instead of 5. On the emulator the dog photo's description
  came 15 s after the share opened, and "For this photo" showed about 7 s after ♪ (Facebook's music
  panel opening and the tags' songs). Texts stay editable: the editor's photo is the one shared, and
  with a text drawn on it ♪ and Share give the editor the drawn photo instead (its description, if
  written, still used). With nothing drawn on it, Share only presses Facebook's Share there, as after
  ♪; pressed before the editor took the photo, Share hands it over as before. Nothing is posted
  earlier than before, but the photo reaches Facebook's editor even for a share the user then gives
  up. The editor shown under the share screen no longer lets the phone turn to landscape (it did under
  the music picker).
- How (`NativeShareController.describeEarly`, `StoryMusic.description`, `MessagesLayerState.turnsScreen`):
  the screen's story share stages its first photo (`ShareOpen.STAGE`, as ♪ does) and asks for its
  caption and then its description in the background; ♪ keeps that editor when the photo on screen is
  still that file. Share and Edit in Facebook wait for the description's Alternative text panel to
  close (Facebook answers within seconds; a panel not open yet is given up), so its Done can't land in
  the middle of the share's own alternative text.
- Testing: `ShareIntoFacebookTest` (the creator takes the first photo as the screen opens, its
  backgrounds still skipped, the phone kept in portrait; Share with nothing drawn only presses, with a
  text hands the drawn photo over; ♪ keeps the editor and its photo); `StoryMusicTest` (a description
  no longer wanted isn't asked for again). Live: `aStorysMusic_fromTheShareScreen_worksFacebooksMusicPanel`
  now runs on the photo the editor took as the screen opened. Since then a story share's first photo
  is in the queue as soon as the screen opens, so a test's wait for the queue no longer waited for
  Edit in Facebook, whose hand-over draws the photos off the main thread first: a test that cleared
  the queue then saw the hand-over fill it again (`aStoryShare_skipsTheCreatorsBackgrounds_untilItsFilesAreTaken`
  on CI, 2026-12-14; brought back on the emulator with a delay before the hand-over).
  `AppHarness.editInFacebook` waits until the share is handed over (the screen gone).
- **Candles alone no longer give birthday songs, and flowers get brighter ones** (the user's photos on
  the phone, 2026-12-11, v1.60.0: a lit Hanukkah menorah got "Happy Birthday" songs; white narcissus
  flowers got only nature's calm moods). A birthday now takes a cake, balloons or the word itself;
  candles, candlelight and a fireplace are dreamy and peaceful; a menorah, Hanukkah, Diwali, Ramadan
  and Eid are celebratory and peaceful; flowers (blossoms, tulips, daffodils, narcissus, a bouquet, a
  garden) are bright and carefree (`PhotoTags`). Testing: `PhotoTagsTest` (a candle, a menorah with
  candles, flowers); no new tag, so the live check's ask for every tag covers it unchanged.
- **The songs for the photo start with well-known songs about what's in it** (same report: the tags'
  songs were mostly obscure library tracks). Facebook's music search finds them: "flowers" gives Miley
  Cyrus's Flowers first, "hanukkah" Adam Sandler's and the Barenaked Ladies', "dog" Who Let The Dogs
  Out, "wedding" Bruno Mars's Marry You (read on the emulator 2026-12-11). Each scene has its own
  search word (a menorah's is "hanukkah", narcissus "flowers": searched as it is, "narcissus" found
  songs about narcissists; travel, nature, food, sport and people have none, their searches giving
  only library songs), and its first ten songs (later ones stray: "candles" gave Candlebox) come
  before the moods' tag songs, which fill the list (30 songs). The search is asked for as the music
  panel asks (it's the same request with the search's text, `story_music.js` `askSearch`), with
  nothing typed in the panel, together with the tags; a song from it is found in the panel by
  searching that word again. Facebook's own theme tags (Valentine's Day, New Year's Eve, Best
  Friends...) were read too, but their songs are library tracks like the moods'. Testing:
  `PhotoTagsTest` (each scene's search, the searches' songs before the tags'), `StoryMusicTest` (a
  photo's search songs first, asked for without typing, and one chosen through its search),
  `StoryMusicJsTest` (`askSearch` sends the panel's request with the text, an empty answer
  reported); the live check asks Facebook for every scene's search (`PhotoTags.SEARCHES`) and fails
  on one that finds nothing.
- **In Hanukkah, candles get Hanukkah songs, and the photo's songs show as they come** (the user's
  Hanukkiah on the phone, 2026-12-11, v1.61.1: Facebook described it only as "May be an image of
  candle holder", which got candlelight songs; and the list was slow to come). A lit Hanukkiah can't
  be told from another candle holder by Facebook's words, so during Hanukkah (its eight days and the
  evening before, from Android's own Hebrew calendar, `Holidays.isHanukkah`) candles search
  "hanukkah" first; the rest of the year they stay candlelight. The photo's list showed nothing until
  its slowest answer came (up to 15 s); it now shows once its searches' songs have come (the list's
  top, which then stays) and grows as the tags' come. The log now says how long each step took from
  the tap on ♪ (`Music: Facebook's panel open after`, `the photo's description read after`, `songs
  shown after`, `all … songs after`), and when the share screen's photo went to the editor, so a slow
  list on the phone shows where it waited. Testing: `HolidaysTest` (Hanukkah 2026, and 2027's into
  January; no live check: it doesn't depend on Facebook), `PhotoTagsTest` (a candle holder in and out
  of Hanukkah), `StoryMusicTest` (the songs shown before a tag Facebook is slow to answer; the live
  check's ask for every search and tag covers the answers, "hanukkah" among them).
- **The photo's songs follow the occasion: any holiday, the day the photo was taken, and what's
  written on it** (the user: Hanukkah is one case of it). Facebook's description names what a photo
  shows, never the occasion, so the app adds what it knows itself, nothing sent anywhere:
  - *Holidays*: Hanukkah, Christmas, New Year's Eve, Valentine's Day, Halloween, Easter, Passover,
    Rosh Hashanah, Ramadan, Eid (al-Fitr and al-Adha), Diwali and the Lunar New Year, each with its
    days (from Android's own Hebrew, Islamic (Umm al-Qura) and Chinese calendars; Easter by its
    formula; Diwali, whose calendar Android lacks, from a table of its days to 2030) and the things
    that show it (Hanukkah: candles, a candle holder, lights; Christmas: lights, gifts, a snowman;
    Halloween: a pumpkin, a costume; Rosh Hashanah: apples, honey, a festive table...). A photo showing
    one in its holiday searches the holiday first ("hanukkah", "christmas", "diwali", "shana tova",
    "eid mubarak"...); what doesn't show it (a dog in December) is as on any day (`Holidays`,
    `PhotoTags`). Android's Chinese calendar puts some new moons a day late (2027's at 23:56 in
    China), so the Lunar New Year counts from the day before.
  - *The day the photo was taken* (its EXIF date, `Holidays.takenOn`) counts as well as today: a
    Hanukkah photo shared a week later still gets Hanukkah songs. A screenshot or a saved image
    without one counts by today only.
  - *What's written on the photo* (the share screen's texts) is the first search, in any language
    ("Happy Hanukkah", "חג שמח"), when short (5 words, 40 characters; a sentence finds songs sharing
    a word with it, so a short layer of its own is taken instead, else none); with a text the photo
    gets songs even when Facebook never described it.
  Up to three searches now (eight songs each) before the moods' tag songs. Testing: `HolidaysTest`
  (each calendar's holidays against their published days, 2026 and 2027; days in several holidays;
  a photo's EXIF day; no live check: it doesn't depend on Facebook), `PhotoTagsTest` (what shows a
  holiday searches it first, in and out of it; the written text first, short only); the live check
  asks Facebook for every holiday's search too (`PhotoTags.SEARCHES`; all found songs on the emulator,
  2026-12-11), and for two written texts, "Happy birthday" and Hebrew's "חג שמח" (Facebook's search
  must find songs for a text as written, in any language).
- **The photo's songs, most relevant first.** On the phone (v1.62.0) a Hanukkiah's list started
  "חנוכיה לי יש", then Leonard Cohen's "Winter Lady": the searches' songs were taken in turn, so the
  "candlelight" search's first came second. The user: most relevant first. The songs now come
  search by search in their order (what's written on the photo, its holiday, what it shows), then
  the moods' tags by tag; in each, the songs another search (or tag) found too come first, then in
  Facebook's order (`PhotoTags.byRelevance`). Testing: `PhotoTagsTest`
  (`songLists_byRelevance_listByList_songsFoundByOthersFirst`, the list's order); no live check: it
  orders what Facebook gave and doesn't depend on its page.
- **Holiday songs show at once.** Timed on the phone (v1.62.1, a Hanukkiah, 2026-12-11): the photo
  went to Facebook's editor as the share screen opened, ♪ was tapped 6.7 s later, Facebook's music
  panel was open 2.9 s after the tap, and Facebook's description of the photo came 4.4 s after it
  (Facebook writes it about 11 s after the photo reaches its editor; asked sooner it answers "No photo
  description available."); the songs then took 0.85 s. The app can't hurry Facebook, so in a holiday
  (today's or the photo's day) the holiday's own searches are asked for as soon as the panel is open,
  and their songs show at once under "Holiday songs" (`StoryMusic.holidaySongs`, under
  `StoryMusic.HOLIDAY`; `PhotoTags.holidaySearches`). The photo's own songs come in above them when
  the description does; a song in both shows once, under the photo. Searches can't go earlier: the
  app asks with the panel's own request, sent when it opens. Testing: `StoryMusicTest` (the
  holidays' searches, their order, none without a holiday, forgotten with the photo),
  `PhotoTagsTest` (`holidaySearches`), `MusicPickerTest` (the section first, the photo's above it,
  a song once); the live check waits for the holiday songs once the panel is open (today's
  holidays' through the picker's own path; out of a holiday, Hanukkah's asked for directly, so no
  day goes unchecked) and asks Facebook for every holiday search (`PhotoTags.SEARCHES`); the
  picker's sections don't depend on Facebook.
- **Facebook's music panel opens sooner, and the photo's description is asked for every second.**
  Measured on the emulator (2026-12-11, ♪ tapped as the share screen opened): 7.5 s from the screen
  to an open panel, 1.2 s of it the layer starting the creator's load, 1.8 s Facebook's server
  sending the creator, 2.9 s its scripts, the photo's upload (1.75 s) and the editor showing it,
  0.6 s the first description ask (which must come before the panel) and 1.1 s the panel's open,
  nearly all of it a fixed second the app waited after the tool's click. The app now looks every
  0.1 s for the panel (`StoryMusic.open`, story_music.js `opened()`, read only: a second click on the
  tool could shut it), and asks for a description Facebook hasn't written yet 0.5 s after the last
  answer instead of 2 s (about a second apart: the photo's songs come about 0.75 s sooner on
  average). The rest is Facebook's (a photo's creator can't load before the share reaches the app).
  The log now times the editor's Alternative text tool turning usable and each caption answer, so
  the phone's log shows the same split; `tools/devtools/recorders/editor-steps.js` records the
  creator's steps. Testing: `StoryMusicTest` (`theMusicPanel_isOpenAsSoonAsItShows`: open as soon as
  the panel shows, not a second on), `StoryMusicJsTest` (`opened()` only looks: no panel opened by
  it); the live check's music panel opening covers `opened()` on Facebook's page. Its music check
  couldn't confirm this on 2026-12-11: after about six runs that afternoon Facebook answered the
  test account's music requests empty (its own panel's For you too).
- **Holiday songs only for a photo of the holiday; flowers by name; Christmas from the 15th.** On the
  phone (v1.63.1, the user's flower photo, 2026-12-11) Facebook described the photo only as "May be
  an image of Lewisia" (earlier that day, "pasque flower and Lewisia"), so it got no songs of its own,
  and the list led with "Holiday songs" (Hanukkah and Christmas) under it. The user: the photo's best
  match first, and no holiday songs for a photo with nothing of the holiday in it. The "Holiday songs"
  section is gone: the holiday's searches are still asked for as the panel opens, shown nowhere
  (`StoryMusic.askHolidays`), so a photo that shows the holiday (a Hanukkiah's candles) has them first
  among its own songs as soon as its description comes, and one only shared in it has none. The
  flowers scene knows flowers by name (Lewisia, crocus, orchid, lily…), and Christmas counts from
  December 15 (from the 1st before). Also timed there: the share started the app anew (just updated),
  Facebook's editor was usable 10.4 s after the screen opened (the emulator's fresh start: 11.2 s), the
  panel open 1.6 s later and the description 0.5 s after that. Testing: `StoryMusicTest`
  (`theHolidaysSongs_goOnlyToAPhotoThatShowsTheHoliday`), `PhotoTagsTest` (a flower named only by its
  plant), `HolidaysTest` (Christmas from the 15th to the 26th); the live check asks Facebook for every
  holiday search (`PhotoTags.SEARCHES`), which `askHolidays` sends, so its own step is gone.
- 2026-12-22: **a story's photo goes to Facebook only once the user taps ♪, Share or Edit in Facebook**
  (`docs/decisions/0009`). Since v1.60.0 the first photo went into Facebook's hidden editor as the
  share screen opened (above), so it reached Facebook even for a share the user gave up. The editor
  still loads under the screen, empty (`readyEditor`); `describeEarly` and `NativeShare.early` are gone.
  "For this photo" comes later for it: Facebook starts on the description at ♪.
- 2026-12-22: **♪ gives Facebook a smaller copy of a large photo**, 2048 px on its longer side
  (`musicFile`, `StoryText.shrink`), as a photo with texts already was: Facebook takes a camera's photo
  seconds longer, and its songs come only after that. On the emulator the first songs came 4.8 to
  7.3 s after ♪ (6.0 on average, 10 runs), against 6.8 to 8.1 at full size. A story of one photo with a
  song is posted from the copy; without a song, and in a story of several, the photos go as shared. A
  photo that size or smaller, and any picture but a JPEG (a screenshot), goes as it is. Facebook's description is
  waited for 2 s at most before the songs (`FIRST_CAPTION_MS`, then its panel is closed,
  `closeCaption`) and looked for every 0.1 s instead of 0.5.
- Testing: `ShareIntoFacebookTest` (no photo offered to the page as the screen opens; Share hands it
  over, with or without a text; ♪ uses the editor already loaded, with a smaller copy of a large
  photo, and Share without a song sends the photo itself); `StoryTextRenderTest` (the copy's size, how
  it looks at a story's size, its colours in Display P3, its EXIF turn, what's left as it is: no live
  check, nothing of it depends on Facebook's page); `StoryMusicTest` (a description that doesn't come
  doesn't hold the songs, and is asked for again); `StoryMusicJsTest` (`closeCaption`). Live:
  `aStorysMusic_fromTheShareScreen_worksFacebooksMusicPanel` now gives the photo to the editor at ♪.

## Edit post: Edit photos

- **"Edit photos" on Edit post.** m.facebook.com's Edit post screen changes a posted post's text and
  audience only: its photos show as a strip under "Photos/videos", with no way to add or remove one
  (read on the user's phone, 2026-12-01; the user's report). The desktop site's Edit post can. The
  app now puts an "Edit photos" button on that row, which opens the user's own profile on the desktop
  site in the Messages layer (`www.facebook.com/me`), where the post's ⋯ > Edit post adds and removes
  photos. The post itself can't be opened there: the mobile site never gives the page its id.
- How (`edit_post_photos.js`, main view): the screen is told by its shape, in any language: an
  MScreen outside the new-post composer (`/composer/`) with a text box and a sideways-scrolling strip
  of server images, the heading being the text block right above the strip. The button posts
  AstryxPage `layerUrl`, which the main view takes only for the story creator and that one address
  (`mainViewOpensInLayer`, `OWN_PROFILE_URL`). Its word is the app's (`editPhotos` in `pageStrings`).
- **A finger's tap on it works** (v1.53 showed the button, but a tap did nothing on the phone): it
  answered only a click, and Facebook's screen takes touches itself, so a finger's tap there gave the
  button none. The tap is now told by where the finger went down and up (on the button, still, within
  0.8 s), whatever covers the row or cancels the touch.
- Testing: `EditPhotosTest` (a real tap on a page that cancels every touch's end and lays a layer
  over the row opens the profile in the layer; it failed with the click-only button);
  `EditPostPhotosJsTest` (the button on the Edit post screen's photos row, opening the
  profile; its word from the app; none on the composer or a screen without a text box);
  `MessagesDesktopTest` (what the main view may open in the layer). Live:
  `editPhotos_opensTheOwnProfileOnTheDesktopSite_inTheLayer` (the button's call opens the desktop
  profile in the layer). The Edit post screen itself is untestable there: the test account has no
  post of its own (the checks never post); it was checked on the user's phone (the button on the row).
- **The profile isn't covered by a chat window** (the user's report, 2026-12-01: Edit photos opened
  the profile under his last chat): Facebook's desktop chat dock, which reopens the last chats at
  the bottom right of any page, is hidden in the Messages layer on pages other than Messages (not
  closed; shown again on Messages; found by its English "Close chat" / "New message" labels).
  Testing: `LayerPopupsJsTest` (hidden off Messages, shown on it); the live Edit photos check finds
  no chat window over the profile.
- **Edit photos now opens the post's own Edit post** (the user's report, v1.53.2: it opened the
  profile, and he still had to scroll to the post and open its editor). The post's first line goes
  along after `#astryx-edit=` (a fragment: it stays in the app); in the Messages layer
  `find_edited_post.js` scrolls the profile, loading older posts, until a post shows that line, opens
  its ⋯ menu (its menu button, `aria-haspopup=menu`, in any language) and presses "Edit post" (an
  English label: in another language the menu stays open for the user). Not found within 40
  screens, or a post without text: the profile, as before. The mobile site gives neither the post's
  id nor its photos' (the number in a thumbnail's file name isn't a photo the desktop site knows).
- A post of one photo got no button: its photo row doesn't scroll, and the screen was told by a
  scrolling row; it's now told by a screen-wide row of the post's thumbnails.
- Back on the desktop Edit post: Facebook's editor ignores Escape, so a popup still open after
  Back's Escape gets its top right corner's close button pressed at the next Back (Facebook then asks
  "Unsaved changes", Discard / Keep editing, even with nothing changed).
- The test account keeps one post for this check, the only one it keeps: one photo, audience Only me,
  text "Astryxbook Edit photos check post, kept, only me" (posted 2026-12-02 with the user's OK).
- Testing: `FindEditedPostJsTest` (an older post found after scrolling and its Edit post pressed;
  nothing pressed without a match); `EditPostPhotosJsTest` (the first line passed along; a one-photo
  post's row); `LayerPopupsJsTest` (a dialog that ignores Escape closed by its close button);
  `MessagesDesktopTest`. Live: `editPhotos_opensTheDesktopEditPost_ofThePost` runs it all on the
  kept post: its ⋯ > Edit Post on the mobile profile, a real tap on Edit photos, Facebook's desktop
  Edit post opened on the post with its photo and no chat window over it, then closed by Back (and
  Facebook's Discard), nothing changed or saved.
- **No Edit photos on a post's own page** (the user's report, 2026-12-06: the button floated over a
  post's text on its "Your post" page). That page has a text box too, the comment box, in a bar fixed
  at the screen's foot and after the post in the page, and its photos were taken for the Edit post
  screen's row. The post's text box now counts only in the screen's flow (not in a fixed or sticky
  bar) and before the photos.
  Testing: `EditPostPhotosJsTest` (none with the text box in a fixed bar after the photos, nor in the
  flow after them). Live: `aPostsOwnPage_hasNoEditPhotos` (the kept post's page, opened by a tap on
  its text on the profile, shows its text and comment box and no button).
- **Replying to a story works again** (the user's report: a reply to a story, a friend's or a
  followed person's, showed only "Reply to Stories on the app"). m.facebook.com no longer takes story
  replies: a tap on a story's Send message bar gets that sheet, with an Open app button, in place of
  its reply box (read on a Galaxy A56, 2026-12-01). The desktop site's stories viewer still has the box:
  `story_reply.js` (main view) opens the same story there, in the Messages layer
  (`www.facebook.com/stories/<bucket>/<card>/#astryx-reply`, the only story address the main view may
  open in the layer, `mainViewOpensInLayer`), and goes Back out of the sheet and the stories viewer,
  so the story doesn't play on under the layer. The sheet and each story the viewer moved on to have a
  history entry of their own (read on the emulator, 2026-12-16): one Back, as before, left the main
  view on the story, and closing the layer showed it again in place of the feed; the main view now
  goes Back until it's off `/stories/` (`leaveStories`). Testing: `StoryReplyJsTest` (Back through a stack
  of the page's entries: two stories and the sheet; a script's own pushState entries, with no tap
  before them, are skipped by Chromium's Back, so they can't stand in). Live: `aStorysReply_opensItOnTheDesktopSite_withItsReplyBoxOnTheScreen`
  checks it whenever a friend's story is in the test account's row (the owner's account, its one
  friend, posting one; found that way). It now waits up to 15 s for the row before saying it's
  untestable, taps the Send message bar again when the viewer moved on to the next story as it was
  tapped (a `story-moved-on` note), and checks that the keyboard comes up for the reply and that the
  first Back closes it, the second the layer. In the layer `layer_story_viewer.js` presses Facebook's
  "Click to view story" (the desktop viewer waits for a click) and fits the reply bar to the screen:
  it was one centred row 690 px wide, its message box and the reactions off both sides of a 384 px
  screen. The reactions are made smaller beside the box and give way while the box has the focus;
  the box's text area (a fixed 248 px in Facebook's style) takes the box's width, so a reply wraps
  before the emoji and Send buttons instead of running under them; the bar stays under the story and
  grows upwards with a long reply, its box opaque, so the story's own text never shows through it.
  The message box is then tapped by the app, once (a real tap: a script's focus() brings up no
  keyboard), so the user is typing at once (the user's report on v1.55.0: the reply box had to be
  tapped again); the page may ask for that tap (AstryxPage `tapReplyBox`) only within a minute of the
  main view opening a story for a reply (`StoryReplyTap`). A reply sheet is taken each time it comes on the screen:
  v1.55.0 remembered the sheet's element, and Facebook shows that same element again for the next
  Send message (the user's report: the second try showed the sheet). Back closes the layer, on the feed. The sheet is told by its Open app button's label or its
  English text, and with Facebook in any other language by its shape (a round picture, a heading,
  one wide labelled button) when it comes within 5 s of a tap at the story's foot, its Send message
  bar.
- Back on a desktop story never sends a reaction: the reactions bar is a dialog, and Back's second
  step for a dialog Escape didn't close (pressing its top right corner's button, v1.53.3) would have
  pressed its Sad. Only a popup at least 200 px each way gets its corner button pressed, or for a
  smaller one the nearest dialog around it that is (the desktop Edit post's 60 px header dialog sits
  in the editor's, its close button at the editor's corner).
- Testing: `StoryReplyJsTest` (the sheet opens the story in the layer and goes Back, by its text or its
  Open app button, and in Hebrew by its shape after a tap on the story's foot, not without one; the
  same sheet shown again taken again, a hidden one left alone;
  another screen over a story, or the sheet elsewhere, left alone);
  `LayerStoryViewerJsTest` (the reply bar on the screen under the story, a long reply's text clear of
  the Send button, the bar's foot kept, the reactions away while typing; Click to view story pressed for
  a story opened to reply, not for one opened from a chat; its message box's tap asked for once, at
  the box, for a story opened to reply only); `LayerPopupsJsTest` (Back never presses a
  story's reaction; the editor's close button found through its header dialog); `MessagesDesktopTest`
  (the reply box's tap given once, within a minute of the story opening); `MessagesDesktopTest`. Live: `aStorysReply_opensItOnTheDesktopSite_withItsReplyBoxOnTheScreen`
  taps someone's story and its Send message on the feed and checks the desktop story's reply box across
  the screen, typing nothing. The test account has no friends: its stories row shows Pages' stories
  at most (National Geographic's), which take reactions only, no reply; so it's untestable there, and
  the flow was tried on the user's phone over DevTools.

## Tab badges and the photo buttons on Home

- **No red blob over Home's icon** (the user's screenshot, 2026-12-06: a red badge with no number
  on the Home tab). m.facebook.com keeps each tab's badges in the page, hidden, and sets them from
  what its server sends: every update sets each badge's hidden state again, but its number only when
  the number itself changed in that update (read in Facebook's script, 2026-12-08). It also empties
  Home's new-posts count ("15+") when Home is tapped, while that badge is hidden, so a badge shown
  again later with no new number is an empty red disc. `empty_badges.js` (main view) hides any tab
  badge whose number is empty, by an attribute of its own on the badge's layers, and shows it again
  as soon as its number comes; a badge Facebook hides itself stays hidden.
- **No Copy and Download buttons over Home's feed** (found by the audit, 2026-12-08). The buttons
  show while a photo, story or reel viewer is open, and one of the viewers' signs was an element
  labelled with "highlight" (a story highlight). m.facebook.com labels a feed photo with its
  description, so a photo described with that word (e.g. "...the highlight of our trip") put both
  buttons over the feed whenever a photo was on screen. A picture's label (`ImageArea`) no longer
  counts (`media_viewer.js`).
- Testing: `EmptyBadgesJsTest` (a badge with no number hidden until its number comes, then hidden
  again when it's emptied; one with its number drawn; one Facebook draws again hidden again; one
  Facebook hides left hidden); `MediaDownloadJsTest` (neither button over a feed photo described
  with "highlight"; it failed with the old selector). Live:
  `theTabBadges_haveTheKeysEmptyBadgesReads_andOnesWithANumberShow` (the tab bar's badges still
  carry the count and hidden keys the script reads, and no badge with a number is hidden). The
  empty badge itself can't be brought on the test account (Home shows it only with new posts from
  friends, which it has none of). The highlight fix has no live check of its own: it depends on a
  post's description; the photo page and reel download checks cover the buttons still showing in
  the viewers.

## Settings gear on group pages

- **A group's page has the Settings gear again** (the user's screenshot, 2026-12-08: a group opened
  from a notification, with no tab bar and no gear). m.facebook.com draws a group as a screen of its
  own, with its own top bar (Back, the group's name, ⋯ and Search, in the group's colour) and no tab
  bar, whether it's opened from a notification or as a link (read on the emulator: no
  `role="tablist"` on the page at all). That's Facebook's; Back goes back to where the group was
  opened from. The gear the app puts in such a bar was missing there: `scripts.js` looked for a bar
  of exactly Back, the title and one box holding the bar's buttons, as on a Page or a post's
  comments, and a group's ⋯ and Search are each an item of the bar. It now takes a bar with any
  number of buttons after the title and puts the gear before the first, drawn in the colour of the
  bar's own icons (white on a group's colour; it was black there).
- Testing: `PageTitleJsTest` (a group's bar, its buttons separate items, white icons on a colour:
  the gear between the title and ⋯, in white, Search left in place; the Page bar's case checks the
  same place). Live: `aGroupsTopBar_hasTheSettingsGear_inItsIconsColour` (the test group opened
  from the feed: the gear in its bar, between the title and the buttons, in the icons' colour).

## Facebook's tab bar on groups, profiles, Pages and posts

- **A group's, a profile's, a Page's and a post's screen have Facebook's tab bar** (Home, Friends,
  Messages, Notifications…), under the screen's own top bar, as Home has it under its header.
  m.facebook.com draws those screens with no tab bar at all (a profile and a Page have their sections' tabs, Posts,
  About, Photos, Reels, in its place), so the bar is the app's copy: `tab_bar_copy.js` (main view)
  keeps the tab bar from the pages that have one (each tab's key, the last word of its aria-label's
  name, English in any language: "Home feed, 1 of 5" is `feed`; until 2026-12-15 Facebook wrote it
  as one lower-case word, "feed, 1 of 5", and the copy lost its Home tab when that changed; its icon, the plain one, as a selected tab shows a filled one; their
  order on the screen) and draws it on a group's screen (`/groups/<id>/…`) and on a profile's or a
  Page's (`/profile.php`, `/people/<name>/<id>/`, `/<name>/`, with its sections' tabs; not search
  results) and on a post's (`/story.php`, as a post opens from its time in the feed or on a Page,
  `/permalink.php`, `/<name>/posts/<id>/`; a full load of a post shows it on Home, which has the
  tab bar), the screen's list moved down by its height. Facebook's tab bar is told from a profile's
  sections by its Home tab, so the sections are never kept as it. Its tabs can't be Facebook's own
  (a tab's tap is an action of the screen it was drawn for): a tap loads the tab's page in full
  (Home `/`, Friends, Messages, Notifications, Marketplace, Menu, Video, Groups, your profile…), a
  second or two instead of Facebook's in-page switch, and Back comes back to the screen. Messages
  goes where Facebook's own Messages tab goes (`messages_tab.js`'s address: the Messages layer with
  Messages in desktop mode). No badges (a copy's numbers would go stale). A tab whose page the
  script doesn't know is left out.
- In Facebook's dark mode (its menu's Dark mode: Facebook picks it on its server, not from the
  phone's) the copy takes the page's background and white icons, as Facebook's tab bar has there;
  the icons' colour is kept for each theme, so one seen in light mode isn't used in dark mode. With
  AMOLED black on, it goes black with the page. In a right-to-left language (Hebrew) Facebook's tabs
  run right to left, Home on the right, and so do the copy's: it keeps them in their order on the
  screen. All checked on the emulator with the test account's Facebook in dark mode and in Hebrew
  (2026-12-09), on a group, a Page, a profile and a post, a tab's tap and Back included.
- A Reels tab is copied too. Facebook shows some accounts a sixth tab, Reels (the owner's phone:
  Home, Friends, Messages, Reels, Notifications, Marketplace; the test account has none), which the
  copy left out as a tab it didn't know. It opens Facebook's Reels by a load of `/reels/` (Facebook's
  own tab opens a reel, `/reel/<id>`). Found on the phone with v1.58.1 (2026-12-09), where the copy
  showed on a profile, a post, the groups list and a group, its Friends and Home opening.
- Found on the emulator while building it: the copy has to take its own touches. Facebook's screen
  box takes none (`pointer-events: none`, inherited), its stylesheet takes them off links and spans
  too, and its page handles every touch itself and cancels the browser's click; the copy takes its
  touches first (window capture), keeps them from Facebook's page and opens the tab under the
  finger. It's placed right after the screen's top bar (found from its Back button, through
  `scripts.js`'s `__astryxPageTopBar`, as for its Settings gear), so Facebook's sheets (a group's
  ⋯) and their dimming, later in the box, are drawn over it.
- Testing: `TabBarCopyJsTest` (the tab bar kept from Home and Notifications, each tab's plain icon,
  an unknown tab left out, a badge's number not taken for an icon; drawn under a group's bar at
  the tabs' height, not the list's, the list moved down; a tab's touch opens its page and Facebook's
  page never sees it; a sheet Facebook opens covers it; drawn on a profile and a Page at each of
  their addresses, their sections' tabs not kept; drawn on a post's page at each of its addresses;
  none on search results or a photo's page; in dark mode Facebook's dark colours, then the ones kept
  from a dark tab bar, black with AMOLED black, the light ones kept apart; in a right-to-left tab
  bar the tabs' order on the screen, their labels between left-to-right marks; a Home of six tabs,
  Reels among them, copied whole, Reels opening `/reels/`). No live check for Reels: the test
  account's Home has no Reels tab (a live check compares the copy with all of Home's tabs, so it
  would see a tab left out there).
  `PageFixture` can keep a page's navigations instead of loading them (`blockNavigations`), and the
  top bars the group and Page tests use are in `PageBars`. Live:
  `aGroup_hasHomesTabBar_underItsTopBar_andItsTabsOpenTheirPages` (Home's tabs, all of them in
  order, on the test group, under its bar; a real tap on its Friends opens Friends, and Back
  brings the group back with the bar) and `aPageItsPostAndAProfile_haveHomesTabBar_underTheirTopBar`
  (the same tabs under NASA's Page's bar, its newest post's, opened from its time, and the test
  account's own profile's). Dark mode and a right-to-left Facebook have no live check: each is a
  setting of the test account's Facebook (its menu's Dark mode and Language), which every other
  check reads in English and light; they were checked by hand on the emulator, as above.

## Sticky navbar: Facebook's own top bar

- **No black band under the header and no gap above Home's feed** (the user's phone, 2026-12-15:
  Facebook's pull-to-refresh spinner in a black band over the tab bar, an empty block under it).
  Facebook now gives some accounts (the owner's phone; not yet the test account) Home with the tab
  bar inside its own top bar (`.fixed-container.top`, 93 CSS px: the 43 px header and the 50 px
  tab bar), the feed's list padded 93 px by the server. Sticky navbar (`sticky_navbar.js`, on by
  default) took that whole bar for the header: it pinned the tab bar again under its 93 px, leaving
  the bar's see-through lower half under the header (the resting spinner showed through it), and
  pushed the feed down a further 143 px. Where the tab bar is inside Facebook's own bar, the script
  now leaves the tab bar, the list and the spinner as Facebook has them, and only keeps that bar on
  screen: down the feed Facebook slides it away (`transform: translateY(-93px)`, then `position:
  absolute !important`, inline), and the script puts it back, fixed at the top, each time (read on
  the phone with real swipes: the bar at the top in every frame, 7 put-backs in three swipes). The
  old layout is handled as before.
- **The top bar no longer slides down on a swipe up** (v1.64.6 on the phone, read per frame: up to
  91 px off the top for about 200 ms on each swipe up). Back up the feed Facebook brings its bar in
  from above (`translateY(-93px)`, a forced layout, then a 200 ms `transition` to none): putting the
  transform back didn't stop the transition it had started. The script pins the bar's `transition`
  off as well (tried live on the phone first: six swipes, three of them up, the bar at the top in
  every one of 912 frames).
- Testing: `StickyNavbarJsTest` (the new layout: the tab bar right under the header, the feed right
  under the tab bar, nothing of Facebook's moved; the bar kept at the top when Facebook slides it
  away down the feed, and with no animation when it brings it back in from above; that slide-in has
  no live check: the test account still gets the old layout, with no such bar to slide). Live:
  `stickyNavbar_keepsTheTabBarOnScreen_downTheFeed` now also checks, at the feed's top, that the tab
  bar sits right under the header's logo row and the feed's first row right under the tab bar, in
  whichever layout the account gets (on the owner's phone with v1.64.5 it read a 60 px band and a
  93 px gap; on the test account's old layout, ok).

## CI: the device log says why a process didn't start

- On 2026-12-15 a CI part's emulator stopped starting processes for 12 minutes (no WebView renderer,
  no test activity of its own process), and every fixed-page test after that failed with "page never
  finished loading". It passed on rerun, and it's the only time in the 58 failed parts' logs kept on
  GitHub (from 2026-10-27). The log a failed part keeps (`.github/scripts/device-log.sh`, also a
  failed daily check's) now has the zygotes' lines (`Zygote`, `ZygoteProcess`, `WebViewZygote`,
  `WebViewZygoteInit`, `ChildZygoteInit`) and Chromium's side of a renderer's start
  (`cr_ChildProcessConn`, `cr_ChildConnAllocator`, `cr_ChildProcLH`, `cr_ChildProcLauncher`, `chromium`
  warnings, the tags as the WebView APK spells them), so the
  next one shows what hung. Tools only, no release.

## Authorship and provenance

- 2026-12-19: rules for keeping the human decisions on record, and what came from upstream apart
  from what the fork added (the "Authorship and provenance" section of `CLAUDE.md`). `LICENSE` keeps
  upstream's own copyright lines word for word again, with Astryxbook's under them (since 2026-10-09
  they had been replaced by an Astryxbook line crediting both). Briefs now go in `docs/briefs/`,
  decision records in `docs/decisions/`, and PRs merge with a merge commit. Files: `CLAUDE.md`,
  `LICENSE`, `docs/briefs/authorship-provenance.md`, `docs/decisions/0001-authorship-clashes.md`.
  Brief: `docs/briefs/authorship-provenance.md`; decisions: `docs/decisions/0001-authorship-clashes.md`.
  Docs only, no release.

## Daily check: the Play Store off during the run

- 2026-12-20: **an update of Android System WebView no longer ends the daily check.** A few minutes
  after the cold boot, the emulator's Play Store updated WebView, and Android force-stopped the app
  under test with it: the check said "Process crashed" (issue 340; also 2026-12-08). `canary.ps1`
  now turns the Play Store off as soon as it has the emulator and back on before it stops it
  (`Set-PlayStore`, `tools/emulator.ps1`), so WebView still updates between runs. Tried on the
  emulator (adb's shell can turn it off and on, no root) and tested with a stand-in adb
  (`tools/emulator.Tests.ps1`). Files: `tools/canary.ps1`, `tools/emulator.ps1`,
  `tools/emulator.Tests.ps1`. Decision: `docs/decisions/0003-play-store-off-during-daily-check.md`.
  Tools only, no release.

## Share screen: why a share failed

- 2026-12-20: **a failed share now says which step failed.** "Couldn't share it" said "Facebook's
  page didn't respond" for every cause. It still says that when the page doesn't start posting
  within 2 minutes on screen. When `share_media.js` reports a failure, the screen now names the
  step from the page's reason: the files, the text, the posting or the song didn't go through
  (`native_share_not_taken`, `_not_typed`, `_not_posted`, `_no_song`, in every language). A
  screenshot then says where it broke (from a failed Feed share on the owner's phone, 2026-12-20,
  with no log to read). Files: `NativeShareController.kt`, `ui/screens/NativeShareScreen.kt`
  (`NativeShare.Failure`), `utils/ShareMedia.kt` (`ShareMediaQueue.failureReason`),
  `utils/jsBridge/ShareMediaBridge.kt`, `extra_strings.xml` (all locales). Decision:
  `docs/decisions/0005-share-failure-says-its-step.md`. Testing: `NativeShareTest` (each reason's
  step) and `ShareIntoFacebookTest`'s failed-share test (a text that didn't go in, said as that).
  There's no live check: the failure is made by the test, not by Facebook's page. The 2-minute case
  has no test of its own: it would wait the full 2 minutes.

## Feed share: a post's text of several lines

- 2026-12-20: **a Feed share from the share screen keeps its text's lines, in order.** A text of
  several lines (the owner's phone, 2026-12-20: two Hebrew lines and a row of emoji, blank lines
  between) never posted. `share_media.js` typed it into Facebook's composer box (Lexical) with
  `insertText`, which dropped its line breaks and put it mid-way into what an earlier try had left.
  Its check then never found the text, because the box's `textContent` has no line breaks, so the
  text went in again on each of 10 tries, its words out of order, and the share failed
  (`captionNotTyped`; Edit in Facebook showed the jumbled box). The text is now pasted (a `paste`
  event with the text, which Lexical takes whole, line breaks as `<br>`, a microtask later) and
  checked with its whitespace aside, before each try. Selecting the box's text and deleting it
  doesn't empty a Lexical box, so the fix doesn't rely on that. Read over DevTools on the emulator's
  composer (`/composer/`, nothing posted). A box that takes no paste (not Lexical) gets the text
  typed line by line. Files: `res/raw/share_media.js`. Testing: `ShareMediaJsTest`
  (`feed_anAutoShare_typesATextOfSeveralLines_once`: its test box takes a paste as Lexical does; the
  old script failed it) and the live check
  `aPhotoPostedFromTheShareScreen_hasItsTextTyped_andFindsFacebooksPost`, now with a text of several
  lines, Hebrew and emoji, checked line by line in Facebook's box (it never presses Post). Both run
  on the emulator.

## Daily check: its report at any length, and a session Facebook ended

- 2026-12-21: **the daily check's issue hears of a run whatever the length of its failure list.**
  The 2026-12-21 run failed all 64 checks: Facebook had ended the test account's session on the
  emulator (its login page in the feed's place, the login cookie kept). Its failure list, every
  check with its message, came to 42,000 characters, and `canary.ps1` passed it to
  `canary-issue.sh` as an argument: over Windows' 32,767-character command line, bash never started
  (PowerShell's error named StandardOutputEncoding), the run said "Couldn't report on GitHub", and
  issue 340 heard nothing of it. The text now goes on stdin (`canary-issue.sh`'s `-`, which hands
  it to gh as `--body-file -`), a failure list is cut at 60,000 characters at a line's end
  (`Get-Shortened`; GitHub refuses a text over 65,536), and a session Facebook ended is said in one
  line, with the counts, as a logged-out app already was (`Get-ChecksFailure`). Files:
  `tools/canary.ps1`, `tools/canary-run.ps1`, `.github/scripts/canary-issue.sh`. Testing:
  `tools/canary-run.Tests.ps1` (`Get-ChecksFailure`, `Get-Shortened`), and the run's real
  `Update-Issue` tried with that day's failure text and a stand-in gh. No live check: it's the PC's
  tooling. Tools only, no release.

## Daily check: an assertEquals failure's message in its report

- 2026-12-25: **the daily check's issue gives every failing check's message.** Issue 378 listed the
  reel comments check with no message: the check fails through `assertEquals`, whose error is JUnit's
  `org.junit.ComparisonFailure`, and the line `Get-ChecksFailure` keeps for a check's message took
  only names ending in Error or Exception. It now takes Failure too. Files: `tools/canary-run.ps1`.
  Testing: `tools/canary-run.Tests.ps1` (`Get-ChecksFailure`), and the function run on that day's
  real output, in Windows PowerShell and in PowerShell 7.7.1 (the scheduled task's since that day).
  No live check: it's the PC's tooling. Tools only, no release.

## Story reply: the message box tapped once the story has settled

- 2026-12-21: **a story's reply box is tapped only once the story has settled.** After a story's
  Send message, the app taps the desktop story's message box so the keyboard comes up. The page asked
  for that tap once the box had held still for 0.2 s, but the reply bar can still move as the story
  starts to play: a recording over DevTools on the emulator showed it move 60 px down 0.4 s after the
  tap was asked for, so the tap landed on the story and the box never got the focus (the live check's
  failure in the run of 2026-12-21, issue 340). A tap on a story can move the viewer on, and one on
  the reactions beside the box would send a reaction. `layer_story_viewer.js` now asks for the tap
  only once the story's video, where it has one, is playing, the box has held still for a second,
  and the box is what's at its middle; a tap that misses isn't tried again. Files:
  `res/raw/layer_story_viewer.js`. Decision: `docs/decisions/0006-story-reply-tap-waits-to-settle.md`.
  Testing: `LayerStoryViewerJsTest` (a bar that moves is tapped only once it holds still, where it
  is then; no tap while the story's video hasn't started, or while something covers the box). Live:
  `aStorysReply_opensItOnTheDesktopSite_withItsReplyBoxOnTheScreen`, run 6 times on the emulator
  with the owner's story in the row: the 3 runs that reached the box all tapped it. The other 3
  failed earlier, the mobile story's Send message not opening the desktop view, and one of the 3
  that tapped found no keyboard though the box had the focus: neither is this change's, and both
  came before it too.
- 2026-12-21: **the story reply's live check taps Send message once more when no sheet came, and
  says more when it fails.** Three runs in a row that morning tapped the story's Send message bar
  and got no "Reply to Stories on the app" sheet, the story still on the screen; the next three got
  it, so the cause is unknown. The check taps the bar again, once, when no sheet is on the screen (a
  `story-no-sheet` note: the daily check opens an issue when it's needed 3 runs in a row), as it
  already did when the viewer had moved on (`story-moved-on`). Its failures now name the sheets on
  the screen, the app's log line for its tap on the message box, and where the layer's focus is
  (the box focused with no keyboard, seen twice the same day). Files: `LiveFacebookCanaryTest.kt`.
  Run once on the emulator with the owner's story in the row (passed). Tests only, no release.

## PiP: a feed post's video fills the window

- 2026-12-21: **PiP from a post's video shows the whole video, not its top half under a black
  band.** Seen on the owner's phone: a landscape video from a post (a Page's, the owner reached it
  from the feed) went to PiP with the window's top 46% black and the video's lower half cut off; the
  same video from its reel page was fine. Read over DevTools on the phone in PiP: focus mode had made
  the video `position: fixed` at 0,0, but it sat 100 CSS px down. m.facebook.com gives a post's card
  `content-visibility: auto` (class `bg-s3`), whose containment makes the card the box a fixed
  descendant is placed in, so the video was placed at the card's top, below the page's own padding;
  focus mode's comment had listed such an ancestor as a known risk. The emulator's test account's
  feed has the style too (on 42 boxes, its video posts' cards among them), but in the cases tried
  nothing in the video's kept chain sat above the card, so the video still showed whole. Focus mode, its keep
  chain and its observer now force a kept ancestor visible through `__astryxForceVisible` whatever
  its display, and that also turns a `content-visibility` other than `visible` off (saved first and
  given back after PiP, as a forced display is); an ancestor that needs neither is left untouched.
  Turned off live on the phone in PiP, the video moved to the window's top and filled it, the card
  kept its size and the video kept playing. Files: `ui/screens/PipScripts.kt` (`PIP_STYLE_FNS_JS`,
  `PIP_FOCUS_MODE_JS`, `PIP_KEEP_CHAIN_JS`). Testing: `PipFocusModeJsTest` (a card with
  `content-visibility: auto` under the page's padding: the PiP video's top is 0, 100 without the
  fix, the card's size stays, and its style comes back after PiP); `MainActivityPipTest`'s
  `HIDDEN_ANCESTORS_JS` counts such ancestors too. Live: the new `aFeedPostsVideo_fillsThePipWindow`
  plays the feed's first video post, unmuted, into PiP and checks that no ancestor of the PiP video
  keeps its `content-visibility` and that the video starts at the window's top left (a gap when the
  feed has no video post, or its card no such style, that run); it shares its PiP steps with
  `aReel_keepsPlayingInPip` (`intoPipAndBack`), which checks the same. On the emulator it passed with
  the fix and failed without it (1 such ancestor).

## Share screen: nothing of one share left for the next

- 2026-12-21: **a post shared without text no longer goes out with the last post's text.** The app
  hands a share to Facebook's page as page values (its text, whether the app presses Post itself, a
  story's alternative texts, AI label and songs), and wrote only the ones a share had. Home's page
  stays through several feed shares, so a value an earlier share set was still there for the next: a
  photo shared without text would be posted with the text before it, and one opened with Edit in
  Facebook had that text typed in. Every value is now written for every share, unset ones too. The
  live checks' dry run (`__astryxShareNoPress`) stays as it was, only ever turned on: turned off
  while a share still waits to press, the check would post for real. Found in a code audit by
  Claude, not seen on a phone. Files: `ui/screens/ShareEffects.kt` (`shareMediaScript`). Testing:
  `ShareMediaJsTest` (`feed_aLaterShareOnThePage_hasNothingOfTheOneBefore`,
  `story_aLaterShareOnThePage_hasNothingOfTheOneBefore`: several shares on one page, through the
  app's own script). There's no live check: the second share needs the first one posted, which the
  checks never do.

## Share screen: one share at a time

- 2026-12-22: **a share that comes while another is still being sent waits for it.** It used to take
  its place without a word, and the stories not posted yet were lost. Now a message says it waits
  (`share_waits`, in every language), and its screen opens once the first is posted, or, if that one
  failed, once it's closed. Files: `NativeShareController.kt` (`waits`, `holdsNext`, `OpenWaiting`),
  `MainActivity.kt` (`onSharedMediaReady`, `openShare`), `extra_strings.xml` (all locales). Decision:
  `docs/decisions/0007-new-share-waits-its-turn.md`. Testing: `ShareIntoFacebookTest`
  (`aShareWhileAnotherIsSent_waits_andOpensOnceThatOneIsPosted`,
  `aShareWhileAnotherFailed_opensOnceThatOneIsClosed_orPostedFromFacebooksEditor`).
- 2026-12-22: **each share keeps its photos in a folder of its own.** All shares used one folder,
  emptied whenever a share came or ended, so two close together could delete each other's files. A
  share's folder now goes once nothing uses it, and a share whose copies are ready only after a later
  one's no longer takes its place. Files: `utils/SharedMediaReceiver.kt` (`withShareFolder`,
  `dropUnusedShares`), `utils/ShareMedia.kt` (`ShareMediaQueue.held`), `IncomingIntents.kt`,
  `NativeShareController.kt`. Testing: `ShareFoldersTest` and `ShareIntoFacebookTest`
  (`twoSharesCloseTogether_theNewerOneShows_withItsFile`).
- 2026-12-22: **a share to a group, the profile picture or a reel takes an older share screen away.**
  A story or feed share left open there, not sent, covered Facebook's page, and its Close ended the
  new share. Files: `NativeShareController.kt` (`drop`), `MainActivity.kt`. Testing:
  `ShareIntoFacebookTest` (`aShareToAGroup_takesTheShareScreenLeftOpenAway`).
- All three were found in a code audit by Claude, not seen on a phone. They have no live check: they
  don't depend on Facebook's page, and a share really being sent would post.
- 2026-12-22: **a share still being copied survives the app being created again** (a new font size,
  display size or language). It was gone without a word; now the copying goes on, and the activity
  there is by then shows it. Files: `IncomingIntents.kt` (`copies`), `NativeShareController.kt`
  (`arrived`, `openFirst`, `OpenShares`, before `OpenWaiting`), `MainActivity.kt`
  (`onSharedMediaReady` gone). Testing: `ShareIntoFacebookTest`
  (`aShareStillBeingCopied_showsInTheActivityCreatedAgain`). Found in the same audit, not seen on a
  phone; no live check, for the same reasons.
- 2026-12-22: **a share pressed but not handed over survives it too.** With its photos still being
  drawn, its screen stayed at "Sharing" for good, or closed as if posted when an earlier share had
  been; now it's back as it was before Share, its songs too, to be sent again. A feed share the page
  hadn't taken yet is offered to the new page. Files: `NativeShareController.kt` (`takeOver`),
  `NativeShareScreen.kt` (`NativeShare.handed`). Testing: `ShareIntoFacebookTest`
  (`aShareStillBeingDrawn_isTheUsersToSendAgain_inTheActivityCreatedAgain`,
  `aStorysSong_goesAlong_afterTheActivityIsCreatedAgain`,
  `aFeedShareHandedOver_isOfferedToThePageOfTheActivityCreatedAgain`). The feed share was found while
  fixing the audit's; none seen on a phone; no live check, for the same reasons.
- 2026-12-22: **a feed post from the share screen goes out only with every photo in it.** The app
  pressed Post once any one picture showed in Facebook's composer, and after 30 s without any. Now it
  waits for each photo's preview, as long as they keep coming (30 s for the next, 90 s in all), and
  otherwise says Facebook's page didn't take the files, posting nothing. Files: `share_media.js`
  (`whenPreviewed`, `photosGiven`), `NativeShareScreen.kt` (`photosNotShown`). Testing:
  `ShareMediaJsTest` (`feed_anAutoShare_postsOnlyOnceEveryPhotoShows`,
  `feed_anAutoShare_whosePhotosDontAllShow_failsWithoutPosting`,
  `feed_anAutoShare_ofTheSamePhotoTwice_isPosted`), `NativeShareTest`; the live check
  `aPhotoPostedFromTheShareScreen_hasItsTextTyped_andFindsFacebooksPost` shares three photos now.
  Found in the same audit, never seen to post an incomplete post.
- 2026-12-22: **two different photos of the same size count as two.** The wait above told photos
  apart by their size, so the same photo shared twice made one preview; two different photos with
  the same byte size counted as one too, and Post could go out with the last still loading. Files of
  one size are now compared byte for byte, a few MB at a time (nothing is read when the sizes
  differ), and one that can't be read counts as its own photo: the share then fails rather than
  posts early. Files: `share_media.js` (`photosGiven`, `sameBytes`, `whenPreviewed`). Testing:
  `ShareMediaJsTest` (`feed_anAutoShare_postsOnlyOnceEveryPhotoShows` now has two different photos
  of one size; the fake bridge's `fill`); no live check: it's the script's own counting, which
  doesn't depend on Facebook's page. Found re-checking the audit's fixes, never seen on a phone.

## Share screen: a story's photo posted unstretched

- 2026-12-23: **a story's Share is pressed only once the story's frame holds still.** A story of one
  photo with no song, shared from the share screen, came out about 10% too tall on the test account,
  cut off at the top (found while checking a photo's sharpness for the owner). Facebook's editor posts
  what its preview shows: the photo's box measured against the frame's, a moment after each change.
  `story_layout.js` fits that frame to the phone in steps over about a second, and one step is a
  frame 329 x 530 px, the photo's shape stretched by the same 10%. The app's Share came 0.1 s after
  the frame's last step. With every request of the page held over DevTools and failed (nothing
  posted, owner's OK), a Share pressed after the frame settled gave Facebook an exact 1080 x 1920
  picture of the photo, both on its canvas and in the file it uploads. `story_layout.js` now tells
  when the frame holds still (`frameSettled`: fitted to 9:16 and its box and its photo's unchanged
  for a second, or unchanged for 5 s when it can't be fitted; no frame found holds nothing), and
  `share_media.js` finds Share to story ready only then, so it's pressed at least 2 s after the
  frame's last change. Files: `res/raw/story_layout.js`, `res/raw/share_media.js`. Testing:
  `StoryLayoutJsTest` (`theFrame_isSettledOnlyOnceFitted_andHoldingStill`), `ShareMediaJsTest`
  (`story_anAutoShare_waitsForTheStorysFrameToHoldStill`). Live: the story checks from the share
  screen now also check, when Share is found, that the frame is 9:16 and settled and that a 9:16
  photo fills it (`assertTheStorysFrameHeldStill`); `aStoryFromTheShareScreen_withItsText_…` and
  `aStorysMusic_fromTheShareScreen_…` passed on the emulator. Not posted: whether a posted story is
  now exact needs a real post.

## Tests: a test page follows the app into its new WebView

- 2026-12-23: **an activity Android makes again no longer fails a test that's loading its page.**
  v1.66.2's release run failed its first try in
  `AttachFromCameraTest.aRequestTheCameraCantAnswer_opensThePickerAtOnce`: about half a minute after
  CI's emulator booted, `MainActivity` was made again (its start-up lines come twice in the device
  log; what made Android do it isn't there). `AppHarness.loadPage` had taken the old WebView, which
  still loaded the page and answered, and the test then looked for its file input in the new one, on
  Home. `loadPage` now checks that the main view's page is in the WebView on screen, and loads it
  into the new one when it isn't (logged under `AppHarness`). The Messages layer's pages are loaded
  as before. Not covered: the activity made again later in a test, after its page has loaded.
  Reproduced on the emulator by making the activity again during the load: `AppHarnessTest` failed
  with the old harness and passes with this one. Test code only, no release. Files:
  `AppHarness.kt`, `AppHarnessTest.kt`.

## Tests: the settings tests ask a reloading page again

- 2026-12-24: **a page asked just as it reloads no longer fails the settings tests** (issue 373).
  `PagesAndSettingsTest.aPageSettingChanged_offersReload_thatScreenReadersCanFindAndPress` failed
  once in 6 runs on 2026-12-23, "the page wasn't reloaded with the new setting". A script sent as the
  page is replaced can go unanswered; `AppHarness.eval` waits 20 s for an answer, the whole of this
  check's wait, so it never asked again. The check now gives up on an answer after 3 s
  (`evalWithin`) and asks again, and its failure message says what the page shows. Tried with
  reloads of the test page on the emulator, 12 each way: one answer was lost each way, which failed
  the old way of asking and not the new; the page had reloaded every time. That the 2026-12-23
  failure was this fits its log (20 s from Settings closing to the failure), but what the page
  showed then wasn't recorded. No live check: it doesn't depend on Facebook's page. Test code only,
  no release. File: `PagesAndSettingsTest.kt`.

## Tests: a tap the page's own script takes isn't sent twice

- 2026-12-31: **the live check of a group's tab bar no longer taps Friends twice.**
  `aGroup_hasHomesTabBar_underItsTopBar_andItsTabsOpenTheirPages` failed now and then as "Back from
  Friends didn't bring the group back". `AppHarness.tapIn` taps again when the page saw no
  `pointerdown`, and `tab_bar_copy.js` takes the touches on its tabs before the harness's listener: with
  Friends slow to open, the harness tapped again, one more page went into the history, and Back from
  there showed Home. Run six times each on main and on another branch, the second tap was in the log of
  all 7 failures and none of the 5 passes. The harness now also counts a `pointerdown` a script stops
  (`TAP_PROBE_JS`). Not known: whether the same failure on 2026-12-10 came from this (the daily check's
  kept log leaves out the harness's lines), and what a user's second tap on Friends does to Back.
  `AppHarnessTest.aTapThePagesScriptTakes_isntTappedAgain` failed with the old harness. Test code only,
  no release. Files: `AppHarness.kt`, `AppHarnessTest.kt`.

## Status bar: icons still seen after picture-in-picture

- 2026-12-30: **the clock and the other status bar icons no longer turn black on black when the app
  comes back from picture-in-picture on a reel.** Seen on the emulator (API 36) with the phone in
  light mode: the icons stayed black until the next page with a light bar. `enableEdgeToEdge`
  (androidx.activity 1.13.0) sets the theme's icon colours again on every configuration change (read
  in the library's code), and a PiP window's new size is one. The app set its own again only after a
  light/dark switch (`uiMode`); it now does after any configuration change, a rotation included. Only
  the icons' colours are set then, not the bars shown: showing them on every change could have brought
  them up over a full-screen video. Files: `MaterialbookWV.kt` (`setBarIcons`), `MainActivityPipTest.kt`.
  No brief and no decision record: a bug fix with no design choice left open. Testing:
  `MainActivityPipTest` `leavingPip_keepsTheBarIconsVisibleOnAReel` (failed before the fix) and
  `aThemeSwitch_keepsTheBarIconsVisibleOnAReel`, and `turningThePhoneInFullScreen_keepsTheBarsHidden`
  (the first app-level test of a full-screen video), on test pages. No live check: the icons are the app's
  own and don't depend on how Facebook's page is built.
- 2026-12-30: **the icons stay right when Android changes something and undoes it at once.** The fix
  above could miss such a change: it looked at the phone's settings after each one and did nothing when
  they were what it had last seen, while `enableEdgeToEdge` had already set the theme's colours.
  Android does this in a light/dark switch (the window's height changed and changed back within 0.1 s in
  CI's device log); `aThemeSwitch_keepsTheBarIconsVisibleOnAReel` failed on it in main's release run, so
  that fix never went out by itself. Now `enableEdgeToEdge` is given the app's own answer (a
  `SystemBarStyle` whose dark-or-light question reads the page's colour), so each time it sets the
  colours it sets the right ones, and the app no longer watches for changes (`setBarIcons` is gone).
  Files: `MainActivity.kt` (`barsLight`), `MaterialbookWV.kt` (`onBarsLight`), `MainActivityPipTest.kt`.
  No brief; how it's fixed was chosen by Claude, not yet reviewed. Testing: `MainActivityPipTest`
  `aChangeUndoneAtOnce_keepsTheBarIconsVisibleOnAReel` (failed on the fix above) and
  `aDarkPhone_keepsTheBarIconsDarkOnALightPage`. No live check, as above.

## Share screen: white bar icons, and the AI label says what it did

- 2026-12-30: **The clock and icons can be seen over the share screen.** The screen is black, but the status
  and navigation bars took their look from Facebook's page under it: over a light page the icons were dark on
  black, and a phone with navigation buttons had a light strip. A light Facebook always did this; *Follow the
  phone's dark mode* brought it to dark ones on a light phone. The bars now go by the share screen's black
  while it's open (`MaterialbookWV.kt`'s `barColor`). Found by Ofir on his phone.
  Testing: `ShareIntoFacebookTest.theShareScreen_overALightPage_hasWhiteBarIcons`.
- 2026-12-30: **The AI label's button says what it did.** The stars turned the label on with nothing but a
  change of the button's colour. A short message now says *Marked as made with AI*, and *AI label removed* when
  it's turned off, in every language. The first text: Ofir, adopting Claude's suggestion. The message when
  it's turned off: Ofir, choosing the recommended option. The translations are Claude's, not yet reviewed.
  Testing: `ShareIntoFacebookTest.theAiLabelsButton_saysWhatItDid`.

## Follow the phone's dark mode

- 2026-12-30: **Facebook's pages can follow the phone's light or dark theme** (issue 382).
  Facebook's mobile site ignores the phone's theme and has only an on/off switch in its menu. The app now
  shows the pages like the phone, both ways and at once, also when the phone changes with the app open.
  The user's Facebook account isn't changed, and its Dark mode can be on or off. The app asks once, the
  first time the two don't match; Settings → Appearance → *Follow the phone's dark mode* changes the
  answer. After a no, or before an answer, pages are as Facebook sends them.
  How: with the phone light and Facebook dark, `page_look.js` gives the page Facebook's light colours in a
  style sheet of its own, before the page is drawn. With the phone dark and Facebook light, Android's
  WebView darkens the page; photos, logos and pages that are dark already are kept out of it. Messages and
  the desktop layout have both looks in the page, and `desktop_look.js` picks one. The photo, video, reel
  and story viewers stay black, and the story creator stays as Facebook sends it. The script checks that
  each lightened screen can be read; if one can't, pages stay dark until the app starts anew, and it's
  logged. With AMOLED Black on, pages are black while the phone is dark and light while it's light.
  Known flaws: Facebook's menu still shows its Dark mode as on while the page looks light; a dark ring can
  stay round the user's own picture; a light page darkened with AMOLED Black on is dark grey, not black;
  with *Desktop layout* on, the app doesn't ask, and the switch in Settings has to be used.
  Files: `res/raw/page_look.js`, `res/raw/desktop_look.js`, `res/raw/media_address.js` (the viewers'
  addresses, moved out of `scripts.js`), `ui/screens/PageLook.kt`, `utils/FollowDarkMode.kt`,
  `ui/components/FollowDarkModeDialog.kt`, `DocumentStartScripts.kt`, `PageBridge.kt`, `MessagesLayer.kt`,
  `MaterialbookWV.kt`, `amoled_black.js`, the setting in `SettingsDataStore.kt`, `SettingsViewModel.kt`,
  `SettingsSections.kt` and `SettingsBackup.kt`, `extra_strings.xml` in every language. Brief:
  `docs/briefs/382-follow-phone-dark-mode.md`. Decision: `docs/decisions/0013-follow-phone-dark-mode.md`.
  Testing: the unit tests `FollowDarkModeTest` (when it asks; the bars' colour) and `PageBridgeTest`;
  `PageLookJsTest` (the colours, what stays white on a colour or on black, what Facebook adds later, the
  viewers, an unreadable screen, the desktop site) and `PageColorsJsTest` (AMOLED Black) on fixed pages;
  the app-level `FollowDarkModeTest` (asked once; yes, no, and the phone's theme changed with the app open,
  both ways, read from the screen). Live: `facebooksDarkPages_areShownLight_andCanBeRead` opens Home, a
  Page, a post, the menu, search and notifications on the test account, whose Dark mode stays on, and fails
  if one isn't lightened or has text that can't be read, or if the photo viewer is lightened. Darkening has
  no live check: the test account would have to be light.
- 2026-12-30: **A highlighted comment is lightened too.** A comment opened from its notification lies on a
  light blue row on Facebook's dark pages as well. `page_look.js` took that row for a coloured surface, which
  keeps what's on it as Facebook sent it, so the comment's bubble stayed dark. A pale surface no longer
  counts as one. Found by Ofir on his phone.
  Testing: `PageLookJsTest.aHighlightedComment_isLightenedOnItsLightBlueRow` (failed before the fix); looked
  at on the test account, with a comment opened from its notification.
- 2026-12-30: **The "+2" on a post's last photo stays white.** The number lies on a dark veil (black, 30%)
  over the photo, but next to the veil in the page, not in it, so `page_look.js` darkened it like any other
  text. What follows a see-through black box right after a photo's box now keeps its colours; this needs
  `:has()` (Chrome 105), and an older WebView shows the number dark, as before. Found by Ofir on his phone.
  Testing: `PageLookJsTest.theNumberOnAPhotosVeil_staysWhite` (failed before the fix). The live check
  `facebooksDarkPages_areShownLight_andCanBeRead` now also opens a public NASA post with more photos than it
  shows, and fails if its number is missing or not white.
- 2026-12-30: **A post in big letters keeps its white text.** Its text lies on the post's dark or coloured
  background, but after it in the page, moved up onto it, so `page_look.js` darkened it: black on black. One
  such post was enough to end the light look (next entry). Seen on the test account's feed; it fits what
  Ofir's phone logged ("1 of 5 texts"), which didn't say which text it was.
  Testing: `PageLookJsTest.aPostInBigLetters_keepsItsWhiteTextOnItsBackground`; the live check
  `facebooksDarkPages_areShownLight_andCanBeRead` opens a public one too.
- 2026-12-30: **The text at the bottom of a story's card stays white.** On a profile, a story's card has "No
  viewers yet" on a dark gradient, again after it in the page, so it came out black. The script's own check
  can't see this one: there's no one colour behind it. Seen on the test account's profile.
  Testing: `PageLookJsTest.theTextOnAStoryCardsDarkGradient_staysWhite` (failed before the fix); looked at on
  the test account's profile.
- 2026-12-30: **One unreadable text no longer turns the light look off.** `page_look.js` gave up for the
  whole app, until a restart, when more than a tenth of a screen's texts couldn't be read: on a screen of
  five, one was enough (Ofir's phone, v1.67.0). Now it takes at least two, still unreadable about 2 s later.
  The log line has their colours, to find the next one by. Ofir's choice: `docs/decisions/0013`, "Giving up
  the light look".
  Testing: `PageLookJsTest.oneUnreadableText_orAScreenStillLoading_keepsLightening` and
  `aScreenThatCantBeRead_turnsLighteningOff_untilTheAppStartsAnew`. Live: the new
  `goingIntoPostsAndAGroup_keepsTheAppLight` goes from Home into two posts and back, then into a group's post,
  and fails if the light look was given up on the way. It only looks.

## Updates: a notice when a new version is out

- 2027-01-01: **The app says when a new version is out.** At most once a day, as it comes on screen, it
  asks GitHub for the latest release. A newer one is announced in a bar at the bottom of the page; *View*
  opens the release on GitHub, and it's installed as before. Closed or opened, the bar stays away until the
  next release. Settings → Updates → *Tell me about new versions* turns it off; it's on by default, but off
  where Android says Obtainium installed the app. No new permission. GitHub sees the phone's IP address, as
  on any visit; the request says only "Astryxbook", and nothing about the phone, the user or Facebook.
  Without a connection nothing shows, and the next start tries again. Debug builds never ask.
  Files: `utils/NewVersion.kt`, `ui/screens/NewVersionNotice.kt`, `MaterialbookWV.kt` (where the bar sits
  and when it may show), the setting in `SettingsDataStore.kt`, `SettingsViewModel.kt`,
  `SettingsSections.kt`, `SettingsContent.kt` and `SettingsBackup.kt`, `extra_strings.xml` in every
  language. Brief: `docs/briefs/new-version-notice.md`. Decision: `docs/decisions/0015-new-version-notice.md`.
  Testing: the unit tests `NewVersionTest` (which version is newer, once a day, each release once, GitHub's
  answer, Obtainium's packages) and `SettingsBackupTest`; the app-level `NewVersionNoticeTest` (shown, its
  button, closed until the next release, switched off, no connection, a failed answer, a check that breaks), GitHub's answer
  stood in for; `SettingsDialogsTest.theUpdatesSwitch_isOnByDefault_saysWhatGitHubSees_andTurnsTheNoticeOff`.
  No live check: it doesn't depend on Facebook's page. Tried by hand on the emulator with a release build
  made as 1.60.0, against the real GitHub: the bar named 1.68.1, *View* opened its page, airplane mode
  showed nothing, and installed as if by Obtainium it didn't ask.

## Posting: a start that comes too late

- 2027-01-01: **A post or story reported just after its screen closed no longer stays "posting".** WebView
  hands a page's message over in a later turn of the main thread, so "posting" could come once the app, or
  the story creator, was already closed, with nothing left to end it. Every later story or feed share then
  waited until the app's process ended; after a story, Messages and the story creator would also have stopped
  opening. Now it never counts as posting, and a notification says it was interrupted, as when the screen
  closes a moment after the start. Found in a failed CI run (53176437792), not seen on a phone.
  Files: `PostingService.kt` (`Posting.startedTooLate`), `FeedPosting.kt`, `MessagesLayer.kt`. Decision:
  `docs/decisions/0016-late-posting-said-interrupted.md`.
  Testing: `FeedPostingTest`; `ShareIntoFacebookTest` (`aPostReportedAsTheAppCloses_isSaidInterrupted_andDoesntStayPosting`,
  `aStoryReportedAsItsCreatorCloses_isSaidInterrupted_andDoesntStayPosting`: the message queued behind the
  closing, as in CI; all failed before the fix). Its `tearDown` now ends what a test left posting, which the
  next test's share waited for. No live check: it's the order of the app's own main thread, which doesn't
  depend on Facebook's page, and a real post would be needed.

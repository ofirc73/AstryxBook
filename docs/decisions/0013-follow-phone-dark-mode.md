# 0013: The app shows Facebook's pages like the phone, dark or light, after asking once

Date: 2026-12-30. Issue 382. Brief: `docs/briefs/382-follow-phone-dark-mode.md`.

Ofir asked for all the considerations to be written down ("plz document all considerations"), so
this record is longer than the others. "Cheff" is the Claude session that looked into the issue and
talked it over with Ofir; the session that builds it is a second one.

**In short:** the app recolours the pages itself, both ways, and never changes the Facebook account.
Ofir decided that ("Yes, build it"), and that the app asks once ("Ask once"), on 2026-12-30: see
"What was decided in the end". The first design, flipping Facebook's own Dark mode switch, was built and
tried, and dropped, because Facebook doesn't reliably keep the change. Its sections are kept as history.

## Context

Facebook's mobile site ignores the phone's theme. Since October the app's night themes
(`values-night*/themes.xml`) give the page `prefers-color-scheme: dark`, and Facebook still came
light. Facebook builds the page dark on its server, from the Dark mode switch in its own menu. That
menu has only an on/off switch, with no "follow the phone" option.

- Inherited from upstream: nothing. Upstream has no such setting; the night themes' dark parent is
  the fork's own.

## First choice: whether and how to follow the phone

Presented by Cheff, decided by Ofir:

- (1) The app flips Facebook's own switch when the phone's theme changes. **Chosen.**
  - Fully automatic, with Facebook's real dark colours, and AMOLED Black still works on top.
  - It depends on Facebook's menu, which Facebook changes from time to time.
  - It changes a setting in the user's Facebook account. Whether that also reaches their other
    devices or the Facebook app is unknown.
- (2) A hint to switch: when the phone and Facebook don't match, a note offers to open Facebook's
  menu at the switch, and the user flips it. Claude's idea. Not chosen.
  - Small and safe, and doesn't touch the account.
  - Not automatic.
- (3) Don't build it: say on the issue that Facebook decides dark mode itself, and point to Facebook
  menu › Dark mode and AMOLED Black. Not chosen.

Cheff first recommended a live look before choosing. Ofir chose "Look live first", then "check deeper
into option 1", then "Option 1, as a setting". Cheff had recommended option 1 as a setting that's off
by default.

Reason for option 1: TODO (Ofir).

## Second choice: the default

Why Cheff first suggested off by default:

- It changes the user's Facebook account, so an update alone would flip their Facebook Dark mode
  without their asking. Someone who likes Facebook dark on a light phone would find it changed.
- It's unknown whether the switch also changes Facebook on their computer or in the Facebook app.
- It's new and depends on Facebook's menu, so if it misbehaves, only those who turned it on are
  affected.
- The app keeps Facebook's own behaviour unless asked: Material You, AMOLED Black and
  picture-in-picture all start off (the comment on `pipEnabled` in `SettingsDataStore.kt`; the rebrand
  commit 7c5342a, "Facebook-original defaults").

The case for on by default, also Cheff's: most users, the person who opened the issue among them,
would get it without searching Settings, and most apps follow the phone's theme.

Ofir's question on it (context for the choice below, not a reason Ofir gave for it): "so what is the
benefit of this new switch if the user needs to go and switch it on. he can just go and set the
dark/light instead".

Cheff's answer: turning the setting on is a one-time step, while flipping Facebook's switch by hand
is repeated every time a phone that changes theme by itself (sunset, a night schedule) changes. For a
phone that's always dark or always light the setting adds nothing. But a setting nobody finds helps
no one.

- (a) Off by default, found in Settings. Not chosen.
- (b) On by default. Not chosen.
- (c) Ask once: off until the phone and Facebook first don't match, and then the app asks. Claude's
  idea, recommended by Cheff: it asks at the moment it's useful, with no searching in Settings, and
  changes nothing without a yes. **Chosen by Ofir ("Ask once").**

Reason for asking once: TODO (Ofir).

## What the live look found

Cheff, 2026-12-30, on the emulator (`astryx_api36`) with the debug app and the test account:

- The switch is at `https://m.facebook.com/bookmarks/`: `[role=switch][aria-label="Dark mode"]`, with
  `aria-checked`. The label is in Facebook's language, so in Hebrew or another language it has to be
  found another way. It has `data-action-id=32669`; whether that is stable is unknown.
- Facebook's dark page: the screen's element, `[data-mcomponent=MScreen]`, has the class `dark-mode`;
  `meta[name=theme-color]` is `#242526` when dark and `#ffffff` when light.
- A real (trusted) touch on the switch, sent with DevTools `Input.dispatchTouchEvent`:
  - turns the page light or dark at once, in the page only;
  - is saved by Facebook a few seconds later, over its open WebSocket: one tap with the app closed 8 s
    after it saved nothing, one left 30 s was saved;
  - can't be held back with DevTools `Fetch` blocking, which doesn't stop WebSocket frames.
- No cookie changed, and the setting survived an app restart, so it's kept on Facebook's server.
- The test account's Dark mode was off for about two minutes during this look and was switched back on.

## Weak points

- Facebook's menu can change, and the switch then isn't found.
- The switch's label is in Facebook's language.
- Each change of the phone's theme is one change of the user's Facebook setting, two a day with a
  night schedule.
- A live daily check that flips it would change the test account's setting every day.

## What the second live look found

The session that builds it, 2026-12-30, with Ofir's OK for two taps, on the same emulator and account:

- The menu has exactly one `[role=switch]`. Its picture (`qFYrqxAfsFr.webp`) and its `data-action-id`
  (32669) were the same with Dark mode on and off.
- A request for `/bookmarks/` made by the page itself (`fetch`) comes back with the switch as Facebook
  has it saved: it told the old state 1.6 s after a tap and the new one 3.3 s after it (1.9 s the other
  time). So the app can know when a change is saved, rather than wait a fixed time.
- From opening the menu to seeing it saved took about 5 s.
- Going back to Home after a tap, Facebook draws Home again, in the new colours and from the top. With
  no tap, Back keeps Home's place. So the place in the feed is lost either way, by Facebook's redraw or
  by a reload.
- The test account's Dark mode was off for about three minutes, then on again, confirmed after a fresh
  app start.

## What the live test of the hidden page found

The building session, 2026-12-30, on the same emulator and account, with Ofir's OK. The app flipped the
switch off three times from its hidden page. **Facebook kept none of them.**

- Each time the switch took the tap and the hidden page turned light. With the hidden page left open
  about 25 s, 25 s and 90 s after the tap, Facebook's menu, asked by `fetch`, still said on. Just after
  the hidden page closed it said off, and later on again. After the third, with the app closed for three
  minutes, the account said on, and Home was dark.
- So what `fetch('/bookmarks/')` says is **not** proof that a change is kept, as the second live look
  above took it to be: it can tell what an open page's session holds. That look never read the switch
  again with every page closed for more than a minute.
- An ordinary tap in the page on screen sends the same two messages as the hidden page's, so the tap
  isn't counted twice.
- Likely cause, not proven: Facebook's page keeps its settings in one block of the browser's local
  storage (`PropertiesStore_v02`, about 52 KB, the size of what it sends when it connects), and its code
  reads Dark mode from a property of such a store. The hidden page and Home share that storage, and Home
  was seen writing the whole block again some 5 s after it loaded. Home's old copy would undo the change.
- It fits Cheff's earlier look, as Cheff told it afterwards: the tap that was kept was given with one
  Facebook page open. The app's main page itself was on the menu, stayed 30 s after the tap and then went
  to Home; after a forced stop and a fresh start Facebook was light and the switch off. It doesn't show
  which copy wins with two pages open, nor how long the app was closed in between.
- The test account's Dark mode was on at the end, confirmed after a fresh app start.

## What the second live test found

The same day, with Ofir's OK for up to six more flips, ending with it on. The page on screen now can't
write Facebook's settings block (`PropertiesStore…`) from the moment of a flip until it's loaded again.
Five flips were used. "Kept" was read after the app had been closed for three minutes.

| Flip | Hidden page open after the tap | Home | The switch | Kept |
|---|---|---|---|---|
| 1, off | 30 s | at its top | turned | yes |
| 2, on | about 3 s | at its top | turned | yes |
| 3, off | about 5 s | scrolled down | stayed on | - |
| 4, off | about 5 s | being scrolled | stayed on | - |
| 5, off | 30 s | at its top | stayed on | - |

- Two things changed between the three flips that weren't kept and flip 1, which was: Home's writes are
  held back, and the hidden page no longer asks for the menu over and over while it waits. The hidden page wrote its block about 1.5 s after the switch turned, and Home wrote none.
- In flips 3 to 5 Facebook answered the tap, with the menu drawn dark again. Why isn't known. Ruled out:
  Home being scrolled (flip 5), the hidden page closing early (flip 5), a change in the switch's markup or
  place (the same as in the morning), the phone's theme (Facebook's page never reads it), and the server
  and the page disagreeing (both said on after a cold start). A limit on how often Facebook lets the
  setting change is possible: it was tapped ten times in 80 minutes. Not tested.
- After each of them the app left it at one tap and Home as it was.
- After flip 1's reload Home's header was once drawn below its tab bar. Not after flip 2 or a plain
  reload. Not explained.
- The test account's Dark mode was on at the end.

## Another way: the app darkens the page

Suggested by Claude (the building session) on 2026-12-30, when Ofir asked for a better idea after the
live tests above, and reviewed by Cheff at Ofir's request. Not decided.

Facebook's own Dark mode stays off, and Android's WebView darkens the light page while the phone is dark
(`WebSettingsCompat.setAlgorithmicDarkeningAllowed`). Cheff had named this built-in darkening to Ofir
before, inside an early option that isn't in the list under "First choice" ("the app paints its own dark
colours over Facebook's light pages"), as a cheaper way that often darkens photos badly. The building
session wrongly told Ofir it hadn't been among the options.

For:
- It changes nothing in the Facebook account, and needs no menu, hidden page, held storage or wait.
- It should follow the phone at once, both ways. To be checked.

Against:
- The colours are Android's guess, not Facebook's. Photos, readability, and the colours a user picks (a
  story's text and background, the lyrics' styles) have to be looked at. (The last: Cheff.)
- It can't lighten a dark page, so Facebook's own Dark mode has to be off.
- It changes only what's painted. The app's status and navigation bars take the page's own colour, so
  they would stay white over a dark page unless the app darkens them too. (Cheff)
- AMOLED Black and Material You look for Facebook's own dark colours.
- It needs a recent enough WebView; without it the page just stays light.

Against flipping the switch, also Cheff's: it now rests on holding back a storage block Facebook doesn't
document, whose other settings may go out of date meanwhile.

If it's chosen, whether it asks once, starts on or starts off is open again: the reason to ask was the
change to the user's account, and this makes none. (Cheff)

Cheff's recommendation, if both work: darkening, unless it looks clearly wrong in photos, story colours
or readability; perhaps with a line in Settings that points to Facebook's own Dark mode.

### What the third live test found (2026-12-30, 14:31 to 14:58)

Four of the six flips Ofir allowed were used, all off, on the test account, whose Dark mode was on.

- **Flipping:** the first was the app's own, with the storage held back. The switch showed off for 30 s in
  the hidden page, the app called it saved, and Home then came back dark: still on after a cold start.
  The second was one tap by hand in Facebook's menu, with no other Facebook page open: light for 30 s,
  dark again at the next load, and still on after three minutes closed and a cold start. So it isn't only
  the app's hidden page that fails: Facebook doesn't reliably keep the change. Why isn't known.
- **Darkening:** the third and fourth taps were made for the light page they give until it's loaded
  again. With the phone dark the app's page was dark at once, and it followed the phone's theme both
  ways with the app open, with no reload. Photos, the story and the comments looked right and were readable;
  scrolling was as smooth as in light (4.8 and 3.4% slow frames dark, 4.2% light).
- The first trial build darkened nothing: compose-webview sets the setting itself, after onCreated. It
  has to be set through the library (`androidWebSettings.isAlgorithmicDarkeningAllowed`).
- Some pictures were made with DevTools' own auto dark, the same engine. The chat and the story editor
  come from Facebook's desktop site, which was still dark: its light colours were switched on in the
  open page only, so those two show how darkening treats them, not a real light account.

Flaws seen in the darkened page:
- The status and navigation bars stay white, as Cheff said. To be fixed.
- Small, simple pictures can be inverted: National Geographic's black logo turned white. One CSS rule
  (`color-scheme: only light` on Facebook's photos) put it right in the open page.
- The bands between posts stay light grey.
- Over Facebook's own dark pages it changes nearly nothing, but grey buttons lose their background: the
  app should leave a page that's already dark alone.

After the last tap the app was closed for three minutes: Dark mode was on again at a cold start, as it
has to stay for the daily check. None of the four was kept.

Not tried: a white flash at a cold start, AMOLED Black, the login screen, reels, full-screen video and
PiP, a story with a plain light background, and the Reload bar of the flipping way.

### After the third live test: Cheff's review and Ofir's answer (2026-12-30)

Cheff looked at the pictures and still recommended darkening, more firmly, since only 2 of the 10 flips
meant to stay were kept. Before a PR, Cheff wanted: dark bars with light icons; pages that are already
dark left alone; a story's light background and text colours shown as they'll be posted (a blocker if
not); the Messages layer included; no white flash at a cold start; AMOLED Black, reels, full-screen
video, PiP and the login screen checked; the daily check's emulator fixed to one theme and setting.

Ofir didn't choose darkening as presented. Reason (Ofir's): someone whose Facebook is set to dark would
have to turn that off for the feature to work. Whether the setting starts on, off or asks once wasn't
answered.

Not decided. What's left that needs nothing from the user and doesn't touch the account (Claude's idea,
not tried): the app also lightens the page when the phone is light and Facebook's own Dark mode is on.
Android has nothing built in for that, so the app would have to recolour the page itself.

### Lightening Facebook's dark pages: tried live (2026-12-30, 15:16 to 15:27)

On the test account with its Dark mode on, in the open page only, with no tap on the switch and nothing
written to Facebook's storage. A prototype script put in through DevTools, not the app's own code yet.
Dark mode was still on at a cold start afterwards.

- Cheff's idea to try first, Facebook's own light styles: they're there on the desktop site (Messages,
  the story editor), where its class `__fb-light-mode` brings them back. On m.facebook.com the class
  `dark-mode` is mostly a marker: the server sends the dark colours themselves.
- There, one added stylesheet maps Facebook's dark greys to its light ones, from the colours the page
  uses, and leaves photos and text on coloured or black surfaces alone. A page, a post, comments, the
  menu, search and the feed came out close to Facebook's real light pages. Once the page's theme-color
  is changed too, the phone's bars follow.
- Scrolling was the same (about 1.9% slow frames without it; 1.9 and 1.0% with it), and a pass of the script
  took 3.4 ms at most.
- Flaws in the prototype: the photo viewer turned grey and has to be left alone; on Home the row to write
  a post stayed dark and the white "facebook" wordmark was lost; the number in a red badge turned black,
  the search box's hint stayed white, and some icons at the top of Reels were lost.
- For: with darkening, the app follows the phone whatever Facebook's own Dark mode is, with nothing to
  turn off and no change to the account.
- Against: it's the app's own recolouring, so a change in how Facebook writes its colours can leave parts
  of a page unreadable until the app is updated. The daily check would have to watch it.

Cheff's review of the lightening pictures: no blocker to building both directions, because a failure
can fall back to Facebook's own dark page, which is what users have today. If Ofir picks it, Cheff asks
for:

- A check on every new screen that text and icons can be read. If not, all of it comes off, the page
  stays dark for the session, and it's logged. Never a half-lightened page.
- A live daily check that lightens the main screens and fails if that check trips; the other daily
  checks stay on Facebook as sent. A test of the mapping on a fixed page as well.
- First of all, whether the page shows dark for a moment at each load or new screen. If it does and that
  can't be fixed, it's a blocker (Cheff).
- The photo viewer left out through media_viewer.js's own selectors, and the order with material_you.js,
  amoled_black.js and tab_bar_copy.js sorted out. AMOLED Black with the phone light may be a choice for
  Ofir.
- Facebook's own light and dark classes in the Messages layer, both ways, if the dark one works alike.
- The time of a pass measured again after a long scroll.

Also against (Cheff): upkeep, since the mapping is tuned to today's exact greys; and Facebook's menu
shows Dark mode on while the page looks light, which may confuse. Tapping it there turns the account
light, and lightening then has nothing to do.

## What was decided in the end

Ofir, 2026-12-30, from what Claude (the building session) presented:

- **The app does both directions itself:** it darkens Facebook's light page when the phone is dark and
  lightens its dark page when the phone is light. **Chosen by Ofir ("Yes, build it")**, after the pictures
  of the lightening trial and Cheff's review, to start with a test for a dark flash. Not chosen before it:
  darkening alone (Ofir's reason: someone whose Facebook is dark would have to turn that off), and flipping
  Facebook's switch. Reason for doing both: TODO (Ofir).
- **How the setting starts**, asked again since the account is no longer changed:
  - Ask once: only people whose phone and Facebook don't match see one question. Recommended by Claude.
    **Chosen by Ofir.** Reason: TODO (Ofir).
  - On from the start. Not chosen. Cheff leaned to it.
  - Off. Not chosen.

### What the build found (2026-12-30, 17:30 to 18:09)

On the emulator's test account, Dark mode on throughout, no flips.

- **No dark flash.** Films of cold starts, a page, the menu, search, notifications and a photo opened and
  closed: from the app's black loading screen straight to the light page. The script runs before the page
  is drawn. In Messages the phone's bars first went dark for 0.6 s; fixed, and filmed again without it.
- Home, a Page, a post, comments, the menu, search, the composer, Marketplace, groups and friends look like
  Facebook's own light pages. The flaws of the prototype are gone, but for a dark ring round the user's
  own picture.
- The phone's theme is followed with the page open, both ways, in Messages, in an open chat and with
  Desktop layout too. A reel keeps playing in picture-in-picture meanwhile.
- The script took 31 ms of a 9 s scroll through the feed.
- Darkening was tried on the logged-out (light) copy of a public Page, shown in the app: dark and readable,
  its photos unchanged.
- Facebook's desktop site itself offers "Switch Facebook to always match system setting?" when the phone's
  theme changes with Messages open. Not touched: a yes changes the account. Whether it would reach
  m.facebook.com isn't known. It comes from Facebook, with or without this feature.

### Details chosen by Claude, not yet reviewed

- **One key, three states.** `follow_dark_mode` isn't set until the user answers or sets it in Settings.
  It's in the settings export.
- **The question** comes about 1.5 s after a page is drawn, with nothing of the app's over it and not in
  picture-in-picture or fullscreen. A tap beside it doesn't answer; Back counts as No. With Desktop layout
  on it isn't asked.
- **The viewers** (photo, video, reel, story) are told by their address, the list `scripts.js` had, and stay
  as Facebook sends them. So does the story creator: a story's colours have to look as they'll be posted.
  (The story creator is now Ofir's decision: see "The story screens stay dark", below.)
- **Unreadable screens:** each screen's texts are measured 0.7 s and 3 s after it comes, against what's
  painted behind them. If at least three, or more than a tenth, have a contrast below 1.7 that they didn't
  have as Facebook sent them, lightening ends until the app starts anew, and it's logged. (Changed the same
  day: see "Giving up the light look", below.)
- **AMOLED Black** paints a page for good, so with it on a page is black or light as the phone was when it
  loaded. When the phone changes, Home is loaded again if it's at its top with nothing typed; elsewhere
  the next page has the new look.
- **Messages** gets Facebook's own dark and light looks, by the classes on its page.
- **The daily check** opens six screens lightened and fails if one can't be read. The other live checks stay
  on Facebook as sent.
- **Darkened bars** get #121212, the colour the WebView gives Facebook's white.

## Giving up the light look (2026-12-30, after the first release)

On Ofir's phone, one unreadable text of 5 on one screen turned the whole app dark until a restart
(v1.67.0). Presented by Claude with a recommendation, chosen by Ofir. Reason: TODO (Ofir).

- (1) At least two unreadable texts, still there when the screen is looked at again about 2 s later.
  **Chosen**, the recommended one. One odd text or a half-loaded screen no longer matters; a really broken
  screen stays up about 2 s longer.
- (2) At least two, decided at once. Not chosen: a screen caught while loading could still turn the app dark.
- (3) The two looks, but only the bad screen goes dark. Not chosen: the app could switch between light and
  dark as the user moves around.

The numbers for bigger screens (three texts, or more than a tenth) stay as they were. The log now has the
colours of up to three kinds of unreadable text, never their words (Cheff's suggestion).

## The story screens stay dark (2026-12-30, after v1.68.0)

With v1.68.0 on a light phone, Ofir saw that the app's share screen was still dark, and asked whether that
was by design. Presented by Cheff with a recommendation, chosen by Ofir ("Keep both dark").
Reason: TODO (Ofir).

It covers two screens, whatever the phone's theme:

- **Facebook's story creator** stays as Facebook sends it.
- **The app's own share screen** (`NativeShareScreen`: Your story, Create post, the text tool and music) stays
  black, as it has been since PR 221. That was never written down as a decision before.

The options:

- (1) Keep both dark. **Chosen**, the recommended one.
- (2) The app's own screens follow the phone; Facebook's creator stays as sent. Not chosen.
- (3) Both follow the phone. Not chosen; Cheff advised against it.

What Cheff told him for (1); these are Claude's reasons, not Ofir's:

- Facebook's creator page is the story itself. Recoloured, it would show colours that won't be posted, such as a
  text story's dark grey background, and the script's own check can't tell.
- On the app's own screen, a photo shows on black as in Facebook's story viewer; the way from Facebook's dark
  editor to the black viewers keeps one look; and there's no second look to test.

## The dropped design (flipping Facebook's switch): Ofir's choices for it

Not in the app. Kept because these were Ofir's decisions at the time.

Presented by Claude with a recommendation, chosen by Ofir on 2026-12-30. He chose the recommended one
each time and gave no reasons: Reason: TODO (Ofir), for each.

**How the app reaches the switch**

- (1) A hidden second page with the same login opens the menu behind the page on screen, taps the
  switch, waits until Facebook confirms the save, and goes away. **Chosen.** The user reads on
  meanwhile and never sees a failure; it costs memory and one more page load per change.
- (2) The page on screen goes to the menu and back under the loading screen. Not chosen. Less code, but
  it interrupts for about 5 s, Facebook redraws Home from the top, and a failure could leave the user in
  the menu.

**The page on screen, still in the old colours once the change is saved**

- (1) Reloaded by itself at Home's top; anywhere else a small bar says the theme changed and offers
  Reload. **Chosen.** No place in the feed and no half-written comment is lost; sometimes it takes a tap.
- (2) Always reloaded at once. Not chosen: the feed jumps to its top some 5 s after the app opens, and a
  half-written comment is lost.
- (3) Reloaded only at Home's top or at the next start, with no bar. Not chosen: the old colours can stay
  for hours.

**Finding the switch in any language**

- (1) The menu's only switch, and only if its state matches the page's colours; with more than one, the
  picture or the English name decides; still unclear, nothing is tapped. **Chosen.**
- (2) The picture only. Not chosen: it stops working whenever Facebook changes the picture.
- (3) Its name in each language. Not chosen: it misses a language not listed, and a reworded one.

**The one-time question**

- (1) A dialog in the middle of the screen with Yes and No. **Chosen.** It can't be missed, and a change
  to a Facebook account gets a clear answer; it interrupts once.
- (2) A bar at the bottom until answered. Not chosen: over Facebook's page, easier to tap by accident.
- (3) A card at the top. Not chosen: easy to scroll past, and the app has nothing like it.

**The daily check**

- (1) Finds the switch every day and reads it as on, and doesn't tap it. **Chosen.** It warns when
  Facebook changes the menu and never changes the test account; a tap that stopped working goes unseen.
- (2) Flips it off and on. Not chosen: two changes to the test account a day, and a run that stops in the
  middle leaves it off for the other checks.
- (3) Not in the daily check. Not chosen: a moved switch would be learnt from users.

Added by Ofir the same day: the daily check also makes sure that the picture and the wording haven't
changed ("so u should check also daily the that the picture or the wording has not chaned").

### Details of it chosen by Claude

- **One key, three states.** `follow_dark_mode` isn't set until the user answers or sets it in Settings;
  the app asks only then. It's in the settings export, so an answer travels to a new phone.
- **When it looks:** once a page is drawn, on coming back to the app, when the phone's theme changes
  with the app open, and when the setting changes. Not while something of the app's covers the page
  (Settings, Messages, the share screen, the lock), in picture-in-picture or fullscreen, or with the
  desktop site, whose dark mode is another setting.
- **What Facebook has saved decides**, not the page's colours alone: the page may be an old one, or one
  that's always dark. The app asks or flips only when Facebook's menu, read in the background, says so.
- **Each phone theme is dealt with once** in a run of the app, whatever came of it: a switch that isn't
  found or doesn't take isn't tried again until the phone's theme changes, the setting changes or the
  app starts anew. So a switch the user flips by hand in Facebook's menu isn't flipped back at once
  either, but it is at the next start, as the setting says.
- **One real touch** (`tapPage`, a `MotionEvent`, which the app already used), never a second: a late
  first tap and a second one would cancel out. It's given once the menu has loaded and the switch has
  held still for a second.
- **The question:** a tap beside it doesn't answer; Back counts as No.
- **The bar** shows for about 10 s, once. After that Home is still reloaded by itself if the user comes
  back to the app with Home at its top. "At its top" is as after a posted story (less than 300 px down),
  and with no text being typed or posted.
- **The daily check** also reads what Facebook has saved, which the app relies on to know a change is
  saved. It fails if the test account's Dark mode is off.
- **The tests** that aren't about this have the question turned off, since it would cover their page: the
  test account is dark and the emulator light. The app tests about it use a stand-in for Facebook's
  menu, so they never touch an account.

## Attribution

- What was decided in the end (the app does both directions; ask once): Ofir, 2026-12-30, from options
  presented by Claude (the building session), whose idea lightening was. Reasons: TODO (Ofir).
- Turning down darkening alone, and the reason for it: Ofir.
- The first design (option 1, as a setting, asking once): Ofir, 2026-12-30, from options presented by
  Cheff. Reasons: TODO (Ofir). Its five choices of how: Ofir, from options presented by the building
  session. The daily look at the picture and the wording: Ofir's own.
- The considerations above are Cheff's unless they're quoted as Ofir's.

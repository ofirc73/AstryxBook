# 0013: The app keeps Facebook's Dark mode the same as the phone's, after asking once

Date: 2026-12-30. Issue 382. Brief: `docs/briefs/382-follow-phone-dark-mode.md`.

Ofir asked for all the considerations to be written down ("plz document all considerations"), so
this record is longer than the others. "Cheff" is the Claude session that looked into the issue and
talked it over with Ofir; the session that builds it is a second one.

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

## How it's built: Ofir's choices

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

## Details chosen by Claude, not yet reviewed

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

- Whether and how (option 1, as a setting) and the default (ask once): Ofir, 2026-12-30, from options
  presented by Cheff. Reasons: TODO (Ofir).
- The five choices under "How it's built": Ofir, 2026-12-30, from options presented by Claude (the
  building session). Reasons: TODO (Ofir). The daily look at the picture and the wording: Ofir's own.
- The considerations above are Cheff's unless they're quoted as Ofir's.

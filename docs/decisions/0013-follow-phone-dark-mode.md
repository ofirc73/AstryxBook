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

## How it's built

Still open; added here as each is decided.

## Attribution

- Whether and how (option 1, as a setting) and the default (ask once): Ofir, 2026-12-30, from options
  presented by Cheff. Reasons: TODO (Ofir).
- The considerations above are Cheff's unless they're quoted as Ofir's.

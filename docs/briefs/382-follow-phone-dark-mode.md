# Brief: issue 382, follow the phone's dark mode

Ofir's words, in the order they came (2026-12-30). What Cheff, the Claude session that looked into
the issue and talked it over with Ofir, said in between is given as Cheff's own account of it and
marked as Cheff's: none of it is Ofir's wording.

> cheff, take a look at issue 382 for Astryxbook

Cheff's: three ways to do it, (1) the app flips Facebook's own Dark mode switch when the phone's
theme changes, (2) a note that offers to open Facebook's menu at the switch, (3) don't build it, and
a recommendation to look at Facebook's page live before choosing. Ofir's answer:

> Look live first

> check deeper into option 1

> if you need, open a new session to help you with that (opus 5.6 high)

Cheff's: what the live look found, and a recommendation of option 1 as a setting, off by default.
Ofir's answer:

> Option 1, as a setting

> call the new session: "Noam"

> wait. why off by default?

Cheff's: the reasons for off by default and the case for on (both in the decision record). Ofir's
answer:

> so what is the benefit of this new switch if the user needs to go and switch it on. he can just go and set the dark/light instead

Cheff's: turning the setting on is done once, while Facebook's switch would be flipped by hand at
every change of a phone that changes theme by itself; for a phone that's always dark or always light
the setting adds nothing; a setting nobody finds helps no one. A recommendation to ask once instead:
the first time the phone and Facebook don't match, the app asks. Ofir's answer:

> Ask once

> plz document all considerations

The task, in Cheff's words as handed to the session that builds it (not Ofir's words):

- A setting, "Follow the phone's dark mode" or similar, that keeps Facebook's own Dark mode switch
  the same as the phone's light or dark theme.
- The first time the phone and Facebook don't match, the app asks once, for example: "Follow the
  phone's dark mode? It changes your Facebook Dark mode setting." Yes turns the setting on; No leaves
  it off. Either way it never asks again, and the answer can be changed in Settings.
- Nothing in the user's Facebook account changes without that yes.
- When the switch can't be found or doesn't take, the app does nothing harmful. It doesn't retry in
  a loop, and it doesn't flip back and forth.

The considerations, with who said what: `docs/decisions/0013-follow-phone-dark-mode.md`.

---

Note (2026-12-30): while it was being built, Ofir chose how from options Claude presented (the
decision record has them), and added:

> so u should check also daily the that the picture or the wording has not chaned

Note (2026-12-30): Ofir's message to Cheff, as Cheff passed it on. The comment on the issue is Cheff's
to write and Ofir's to OK, not part of this task:

> also in the opened issue, so the reporter will see our final design

Note (2026-12-30): after the first live tests, Ofir asked the building session for a better idea, and it
suggested that the app darkens Facebook's light page itself when the phone is dark. Ofir:

> BTW Noam, if you have better suggesion for this issue then I'll be happy to hear it

> yes, try it too but plz get a review from cheff too

Note (2026-12-30): after the third live test Ofir was asked to choose between the app darkening the page
(recommended by Claude, both sessions; Facebook's own Dark mode then has to be off), flipping Facebook's
switch, and dropping the feature. Ofir's answer, choosing none of the three:

> so if my face book is set to dark mode then I'll need to disable it so thus feature will work correctly. I don't this is the oath o want to go with

Note (2026-12-30): Claude then suggested that the app does both directions itself, also lightening the
page when the phone is light and Facebook's own Dark mode is on, and asked to try it on the test account
without flips. Ofir:

> yes, try it

Note (2026-12-30): after seeing the pictures of that trial and Cheff's review of it, Ofir was asked whether to
build this into the app, starting with a test for a dark flash on the emulator's test account. Ofir:

> Yes, build it

Note (2026-12-30): asked how the setting starts now that the account isn't changed (ask once, on from the
start, or off), Ofir chose:

> Ask once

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

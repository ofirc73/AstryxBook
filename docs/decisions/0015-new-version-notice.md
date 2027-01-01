# 0015: The app says when a new version is out

Date: 2027-01-01. Brief: `docs/briefs/new-version-notice.md`.

"Cheff" is the Claude session that gave Ofir the options for the feature; "Dor" is the one that built
it and asked about the details.

## Context

- The app has no update check. New versions are APKs on GitHub Releases, which people install by hand
  or with Obtainium, as the README suggests.
- Each merge that changes the app makes a release: December 2026 had 61, on 17 different days.
- Inherited from upstream: nothing. Upstream has no update check.

## First choice: what to build

Presented by Cheff, decided by Ofir:

- (1) A "new version" notice: the app checks GitHub at most once a day and shows a button that opens
  the new release, which is installed as before. No new permission; a switch turns it off. Each check
  tells GitHub the phone's IP address. **Chosen.** Cheff's recommendation.
- (2) Full in-app update: the app also downloads the new version and starts installing it. Needs
  "install unknown apps" allowed once; more work and more to test, and it saves a step each time.
- (3) Leave it: Obtainium already keeps the app updated.

Reason (Ofir): "improve app's update usability"

## Second choice: on or off by default

Presented by Dor, decided by Ofir:

- (1) On, but off where Android says Obtainium installed the app. **Chosen.** Dor's recommendation.
  Its cost: phones contact GitHub daily without having been asked. Obtainium can install in ways that
  hide that it did, so some of its users may need the switch.
- (2) Ask once, at the first start.
- (3) Off until turned on.

Reason (Ofir): "improve app's update usability"

## Third choice: how it looks

Presented by Dor, decided by Ofir:

- (1) A bar at the bottom of the page, with a button to the release and a close button. **Chosen.**
  Dor's recommendation. Its cost: it covers a strip of the page until closed.
- (2) A dialog, like the one for an old Android System WebView.
- (3) Only a line in Settings, by the version.

Reason (Ofir): "improve app's update usability"

## Fourth choice: when a closed notice comes back

Presented by Dor, decided by Ofir:

- (1) A week later at the earliest. Dor's recommendation, not taken.
- (2) At the next release: each version is announced once, at most one a day. **Chosen.** Its cost, as
  presented: at December's pace, a notice about every other day.
- (3) Only for new features (1.68 to 1.69, not 1.68.0 to 1.68.1).

Reason (Ofir): "improve app's update usability"

## Fifth choice: the switch and what's said about privacy

Presented by Dor, decided by Ofir:

- (1) A new Updates section at the bottom of Settings, with "Asks GitHub at most once a day. GitHub
  sees your IP address" under the switch, and the same in the README. **Chosen.** Dor's recommendation.
- (2) The switch in the Privacy section, with the same words.
- (3) The Updates section, with the IP address mentioned only in the README.

Reason (Ofir): "improve app's update usability"

## Details chosen by Claude (Dor), not yet reviewed

- The app asks as it comes on screen, when a day has passed since it last asked. An answer that fails
  counts as the day's, since GitHub may have seen the address. Without a connection GitHub was never
  reached, so the next start asks again.
- *View* counts as closing: that version isn't announced again, even if it wasn't installed.
- A notice that wasn't closed is there again at the next start.
- The bar waits while something is over the page: Messages, Settings, the share screen, a fullscreen
  video, picture-in-picture, app lock, the keyboard.
- The request carries only the app's name. Android's own User-Agent would name the phone's model.
- Debug builds never ask: GitHub's releases can't update them.
- The switch is exported with the other settings; what the phone heard of new versions isn't.
- The translations, the wording of the switch ("Tell me about new versions") and of the bar.

## Attribution

- Decisions: Ofir, 2027-01-01: the first by answering Cheff's options, the others by choosing among
  Dor's.
- Reasoning: one reason from Ofir, quoted word for word, given for all five choices. The costs are Claude's.

# 0011: The music picker gives up after 45 seconds, with Try again, and says what it waits on

Date: 2026-12-24.

## Context

On the phone, away from home on a weak mobile signal (2026-12-24), ♪ showed "Getting your story ready
for music…" for about 4 minutes, then "Facebook's music isn't available now". A few metres on, with a
better signal, the same steps loaded the songs. The Facebook app, on the same signal, opened its music
quickly.

The app has no direct way to Facebook's music: ♪ gives the photo to Facebook's desktop story editor,
hidden under the share screen, and opens that editor's music panel (decision 0009: the photo goes
only after the tap). On a weak signal that takes minutes, and nothing gave up sooner: the photo's
caption was asked for for about a minute, then the panel's open was tried 60 times, each try waiting
up to 5 s for a busy page. Closing the picker and tapping ♪ again did retry, but nothing on the screen
said so.

Which of the steps was slow on the phone wasn't measured: the phone wasn't connected, and the
emulator run meant to slow the connection didn't get to the check (its storage was still locked
after a cold start).

- Inherited from upstream: nothing. The share screen and its music picker are the fork's own.

## Decision

From ♪, Facebook's music panel gets 45 seconds to open. Past that, the picker says Facebook's music is
slow on this connection and shows Try again, which loads the editor again for the photo and waits
anew. Edit in Facebook stays the other way.

While it waits, the picker says which step it's on: "Sending your photo to Facebook…" until
Facebook's editor has the photo, then "Opening Facebook's music…".

## Options considered

Proposed by Claude, decided by Ofir:

- (A) A time limit with Try again. Chosen, first with 30 seconds (Claude's suggestion; a normal open
  took 5 to 8 s, decision 0009), then raised to 45 seconds by Ofir (2026-12-24), on Claude's
  suggestion, once the emulator's good connection took 20 to 25 s (below).
- (B) A, plus showing which step the picker is on (the photo going to Facebook, the music opening).
  Added by Ofir after choosing A (2026-12-24), "for better usability". Claude had noted it's more to
  keep working, since the steps are read from Facebook's page.
- (C) A, plus a smaller photo copy (1080 px instead of 2048) when Android reports a slow connection.
  Not chosen: Ofir can wait for a better signal (2026-12-24). It would also have changed what's
  posted with a song, which 0009 settled.

Reason for A and its 45 seconds (Ofir, 2026-12-24): "I found it fair enough for a low signal timeout."
For B (Ofir): better usability.

## Details chosen by Claude, not yet reviewed

- The 45 seconds run from the tap, also while the app is away. Coming back after them shows the slow
  message, and Try again.
- Try again keeps a song the photo already has, and puts it in again, as for another photo.
- The page not taking the photo still says at once that music isn't available, without Try again
  (decision 0009's case, not a slow connection).
- The live checks that open the panel stop waiting when the picker gives up, and say so.
- B's two steps: the photo's step ends when the app's wait for the photo's caption ends (the editor's
  Alternative text tool usable, so the photo is in, and its answer read or given up on). No step is
  read from Facebook's page beyond what ♪ already read, so nothing new can break when it changes.
  "Getting your story ready for music…" became "Sending your photo to Facebook…".

## Measured on the emulator

The live music check, 2026-12-24, on the first share after a cold start, ♪ tapped as the share screen
opened: the panel opened after 20.7 s, 18.3 of them until the editor had the photo. Run twice more
on the same emulator: 20.4 s and 25.0 s, about 18 to 19 s of them until the editor had the photo.
That's within 30 s, but too close to it, and far over decision 0009's 5 to 8 s: hence 45 s.

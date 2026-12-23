# 0009: A story's photo goes to Facebook only after ♪ or Share

Date: 2026-12-22.

## Context

Since v1.60.0 a story's first photo went into Facebook's hidden story editor as soon as the share
screen opened, so that Facebook had its description, and the songs for it, sooner. The photo so
reached Facebook even when the user then closed the screen without sharing. Nothing was posted, but
nothing on the screen said so either. Found in a code audit by Claude (2026-12-21).

The other side of it: with the photo sent only at the tap, the songs come later. Ofir set the limit:
5 seconds from ♪ to the first songs is acceptable.

## Decision

- Facebook gets a story's photo only once the user taps ♪, Share or Edit in Facebook.
- ♪ hands over a copy of a large photo, 2048 px on its longer side, instead of the photo itself. In a
  story of one photo with a song, that copy is what's posted.
- No setting for it.

## Options considered

When the photo goes. Proposed by Claude, decided by Ofir:

- (1) Only after ♪ or Share. Chosen.
- (2) Keep sending it as the screen opens, and say so on the screen. Rejected.
- (3) A setting for the early sending, off by default. Rejected.

How the songs come sooner. The switch was Ofir's idea, the copy Claude's; decided by Ofir:

- A smaller copy at ♪. Chosen, with its quality to be tested.
- The photo at full size. Rejected.
- A switch that skips the songs for the photo. Rejected: Facebook's description takes under a second
  of the wait, most of which is Facebook taking the photo.

## What was measured

On the emulator with the real Facebook, nothing posted (2026-12-22). From ♪ to the first songs, a
3000 x 4000 photo of 2.2 MB:

- Full size: 6.8 to 8.1 s (4 runs).
- The copy: 4.8 to 7.3 s, 6.0 s on average (10 runs). So it's often still over the 5 s asked for: the
  rest is Facebook's own time. Not measured on a phone.

The songs for the photo itself ("For this photo") come later than before too: Facebook writes the
description some seconds after it gets the photo.

The copy's quality: five photos (each tall and cropped) and a chart of small text and fine lines,
copied by the app, then brought to 1080 px wide and saved as a JPEG, as a story is shown. Side by
side the photos look the same; very small red text on yellow is slightly duller. Structural
similarity to the original: 0.965 to 0.996 with the copy, 0.969 to 0.996 without it (the chart:
0.964 and 0.992). What Facebook makes of it once posted wasn't compared.

## Details chosen by Claude, not yet reviewed

- Only a JPEG larger than 2048 px is copied. Other pictures go as they are: a PNG is a screenshot,
  whose text a JPEG blurs, or see-through, which it turns black; a HEIC photo's turning wasn't tested.
- The picker closed without a song: Share sends the photo at full size. So do Share without ♪, and a
  story of several photos.
- Facebook's description is waited for 2 s at most before the songs, and asked for again behind them.

## Attribution

- Decision: Ofir, on 2026-12-22, choosing among the options above.
- Reasoning: the facts above were gathered by Claude, who recommended both choices. Ofir's
  reason, adopting Claude's explanation: a photo shouldn't reach Facebook before the user decides to
  share it, and waiting about 5 seconds for the songs is acceptable.

# 0016: A post or story reported just after its screen closed is said to be interrupted

Date: 2027-01-01.

"Avi" is the Claude session that found the cause, gave the options and built the fix. "Dor" is the
session that passed the question to Ofir and the answer back.

## Context

- Facebook's page tells the app when a post or story starts posting. WebView hands such a message over
  in a later turn of the app's main thread, so the last one can come when the page is already closed.
- The app then counted a posting that nothing was left to end. After a post, every later story or feed
  share waited for it until the app's process ended. Found in CI (2027-01-01), not seen on a phone.
- When the screen closes a moment after the start instead, the app already says it was interrupted:
  "Your post wasn't posted: the app was closed while posting it." or "Couldn't tell whether your story
  was posted. Tap to check."
- Inherited from upstream: nothing. Posting in the background is the fork's own (2026-11-02).

## Options considered

Presented by Avi, decided by Ofir. Nothing stays posting with either:

- (1) Say it was interrupted, with the notifications above. **Chosen.** Avi's recommendation. Its cost:
  backing out of a composer with a photo in it can count as posting, so the post's message can be wrong,
  as it already could be.
- (2) Say nothing, only log it. Its cost: someone who taps Post and closes the app at once isn't told
  that the post may be lost.

Ofir's words, as passed on by Dor: "tell Avi to say it was interrupted".

Reason (Ofir): "better usability"

## Details chosen by Claude (Avi), not yet reviewed

- Stories are fixed in the same change. Ofir was told of that plan with the options and didn't comment.
- Such a start still counts as one for the share screen, so a share already sent isn't offered again.

## Attribution

- Decision: Ofir, 2027-01-01. The reason, quoted word for word, was given after the release (v1.69.1).
- The options, their costs and the recommendation: Claude.

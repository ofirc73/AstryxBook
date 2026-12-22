# 0007: A share that comes while another is being sent waits its turn

Date: 2026-12-22.

## Context

A share sent from the app's own share screen can take a while: each photo of a story is a story of
its own, posted one after another, and only while the app is on screen. A new share that came
meanwhile (from the gallery, say) took its place at once. The stories not posted yet were never
posted, and nothing said so: the wait that would have reported it ended with the share it was for.
Found in a code audit by Claude (2026-12-21), not seen on a phone.

- Inherited from upstream: nothing. The share targets and the share screen are the fork's own.

## Decision

The new share waits. The first one finishes, then the new one's screen opens by itself; a short
message says it's waiting. If the first one fails, the new one opens after the failed one is closed.

## Options considered

Proposed by Claude, decided by Ofir:

- (1) Queue the new share. Chosen. Its cost: a wait of up to 2 minutes a story when Facebook's page
  is stuck.
- (2) Ask: wait for the first, or stop it and share the new one. Rejected.
- (3) Decline the new share with a message, to be shared again. Rejected.

## Details chosen by Claude, not yet reviewed

- "Being sent" goes on until Facebook has the story or post, not only until it starts uploading:
  the next share's page would take the upload with it. It also covers a story or post uploading that
  didn't come from the share screen. The wait for an upload is at most 10 minutes (`POSTING_WAIT_MS`).
- A failed share the user goes on with through Edit in Facebook holds the next one until something
  is posted, or until the app is opened again.
- A story that starts uploading and then fails doesn't hold the next share. Facebook's editor kept
  for another try is then replaced; the "couldn't be posted" notification still shows.
- Several can wait, first come first. One that waited isn't replaced by a newer one either.
- A share the user was still preparing, not sent, is replaced by a new one, as before. That now
  includes a new share to a group, the profile picture or a reel, which left the old screen on top.
- Shares that wait are kept in memory only: they're lost if Android ends the app.
- With more than one share waiting, the app doesn't go back to the sharing app between them.

## Attribution

- Decision: Ofir, choosing option (1) on 2026-12-22.
- Reasoning: proposed by Claude: nothing is lost and there's nothing to answer. Ofir's own reason:
  none on record beyond Claude's recommendation, which Ofir took as proposed (asked on 2026-12-22;
  Ofir didn't remember one, and had Claude fill this in from the conversation).

# 0005: A failed share says which step failed

Date: 2026-12-20.

## Context

When a Story or Feed share sent from the app's own share screen didn't post, the screen said one
thing for every cause: "Couldn't share it: Facebook's page didn't respond." The owner hit it on the
phone on 2026-12-20 (a Feed share of one photo with a caption of several lines), with the phone
unplugged, so there was no log to read, and the screenshot couldn't tell the causes apart.

The screen fails a share in two ways (`NativeShareController`): the page doesn't start posting
within 2 minutes on screen, or `share_media.js` reports `failed` with a reason: `notTaken`,
`unreadable`, `noComposer` (the files didn't go in), `captionNotTyped` (the post's text didn't go
in), `notPosted` (Post or Share to story didn't post), `noSong` (a story's song didn't go in).

- Inherited from upstream: nothing. The share screen and `share_media.js` are the fork's own.

## Decision

The screen names the step: no answer in 2 minutes (the old words), or the files, the text, the
posting or the song, by the page's reason (`NativeShare.Failure`, `Failure.of`). A reason it doesn't
know reads as not posted.

## Options considered

Proposed by Claude, decided by Ofir:

- (1) One message per step, five in all, each in every language. Chosen.
- (2) Two messages: no answer, and one generic "Facebook's page couldn't finish it" for every reason
  the page gives. Rejected. It's smaller, but the screenshot still wouldn't say which step broke.

Before that, Ofir had asked for two messages (no answer, and "didn't take the files"). That split
was Claude's suggestion, made before Claude saw that the page's `failed` has several reasons, so
the second message would have been wrong for a caption that didn't go in. Claude asked again, and
Ofir chose (1).

## Details chosen by Claude, not yet reviewed

- `unreadable` and `noComposer` count as files not taken: in both, the files never reached
  Facebook's editor.
- An unknown or empty reason reads as "didn't post it", which is true of any failure.
- The words: the old message's start and end ("Couldn't share it: …. Finish it in Facebook's
  editor, or close.") around the step, in every language the app has.
- The toast `ShareMediaBridge` shows on the page's `failed` stays as it is.

## Attribution

- Decision: Ofir, choosing option (1) on 2026-12-20.
- Reasoning: proposed by Claude, in option (2)'s rejection above. Ofir's own reason: the same, a
  screenshot of the failure alone says which step broke (asked on 2026-12-20).

# 0014: A story counts as posted on Home and its own page too, and the app says when it can't tell

Date: 2026-12-31.

## Context

Ofir posted a story from his phone (v1.68.0). "Posting your story…" stayed on for a long time, then
a notification said "Your story wasn't posted: the app was closed while posting it." The story was on
Facebook all along.

The app took a story as posted only when Facebook's page moved to exactly `/stories`. Facebook has
gone to other pages with a story posted: Home, and the story's own page (`/stories/<id>/`), both
noted in October. On Home the app closed the story creator itself and at once said "wasn't posted: the
app was closed"; on the story's own page it went on "posting" until something closed the creator, and
then said the same. Whichever way the creator went, the app couldn't know that the story wasn't up.

Which page Facebook went to on Ofir's phone isn't known: the log didn't say. The daily check's story
that morning went to `/stories` as usual.

- Inherited from upstream: nothing. Stories posting in the background are the fork's own (2026-11-02).

## Options considered

Proposed by Claude, decided by Ofir (2026-12-31):

- (1) Wording only: the notification says the app can't tell, and a tap opens the user's stories.
- (2) Wording and pages: (1), and Home and the story's own page count as posted once Share to story
  has started posting; the log says which kind of page it was. Chosen, with more logs (below). Its
  cost: a wrong "posted" if Facebook ever goes Home without posting.
- (3) Check Facebook first: (2), and the app looks at the user's stories page before it says anything
  it isn't sure of. Not chosen.

Ofir's words: "go with wording and pages and also add logs to if the app was closes, swiped or what
ever complete the puzzle".

Reason: TODO (Ofir).

## Decision

- Once Share to story is posting, Home, the story's own page and `/stories` all mean posted, whether
  Facebook moves there in the page or by a full load.
- A creator that goes while posting is said as "Couldn't tell whether your story was posted. Tap to
  check." The tap opens the user's own stories.
- The log says how the creator, or the app, went away while a story was posting.

## Details chosen by Claude, not yet reviewed

- The logs, all under `Astryxbook`: the kind of page the posting creator went to (`Posting: the story's
  page went to …`); why the creator went (`Posting: the story creator went while posting: …`: the app
  closed, the activity created again, a link, log out, a lost renderer, …); the app swiped away from
  Recents; and, at the next start on Android 11 and later, how the app's last processes ended and
  whether something was posting then (`App: its process ended …`), for when Android ends the whole app
  and there's no notification at all. No addresses, ids, names or text.
- A login page, or any other page, doesn't count as posted: the posting goes on as before.
- A "Posting your story…" whose page never moves on still stays until the creator goes. No time limit
  was added.
- The feed post's notification makes the same claim ("Your post wasn't posted: the app was closed while
  posting it.") and was left as it is; Ofir was told, and hasn't asked for it.
- The wording in the other eleven languages is Claude's.

## Attribution

- Decision: Ofir, choosing option (2) with the added logs on 2026-12-31, in the reviewing session
  ("Cheff"), which passed his words on to the session that built it.
- The options and the recommendation of (2): Claude.

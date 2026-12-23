# 0010: The music list's live check taps Add music a second time, with a note

Date: 2026-12-23.

## Context

The live check `theStoryEditorsMusicList_isClosedByATapOnDiscard` taps Add music in Facebook's story
editor and expects the music list to open. It failed there in the runs of 2026-12-02, 12-16 and
12-23 (issue 366). On 12-23 it was the only one of 65 checks to fail, and the two other checks that
use the list passed in the same run.

Run alone right after on the same build (8e3ea33), it passed 5 of 5. A recording over DevTools
showed the tool usable before the tap each time, and the list open 0.6 to 1.8 s after it. So why the
tap sometimes brings no list isn't known. The app's own opening of the list (`StoryMusic.open`)
already tries again.

- Inherited from upstream: nothing. The live checks and the story editor's layout are the fork's own.

## Decision

A first tap that opens no list is made once more. The check then passes with a note
(`story-music-second-tap`) that says what the first tap hit. The same note 3 runs in a row opens the
"workarounds needed" issue, so a tap that stops working isn't hidden.

## Options considered

Proposed by Claude, decided by Ofir:

- (1) A second tap with a note. Chosen.
- (2) Only log more: the check still fails, and says what the tap hit. Rejected. It's stricter, but
  gives a false alarm now and then.
- (3) Leave it. Rejected. The issue closes with the next passing run, and nothing is learned when it
  happens again.

## Details chosen by Claude, not yet reviewed

- The first tap keeps its 15 s, as before, so what counted as a failure now counts as a second tap.
- No second tap with a dialog on the screen: the first one then did something else, and the check fails.
- What's recorded: the finger's touches and clicks, by the tool's label or else the element's tag and
  role, and each opening and closing of a popup, with times. No names from the page.

## Attribution

- Decision: Ofir, choosing option (1) on 2026-12-23.
- Reasoning: the options and their downsides are Claude's, who recommended (1). Ofir's reason,
  adopting Claude's explanation (2026-12-23): a real break wouldn't stay hidden, since a second tap
  needed three runs in a row opens the "workarounds needed" issue.

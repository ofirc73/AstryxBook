# 0006: The story reply's tap waits for the story to settle, and isn't tried again

Date: 2026-12-21.

## Context

A reply to a story opens it in the desktop viewer in the Messages layer, and the app taps the
story's message box for the user, once, so the keyboard comes up (`layer_story_viewer.js` asks with
AstryxPage `tapReplyBox`; `StoryReplyTap` gives one tap within a minute). The page asked for the tap
once the box had stayed in the same place for two looks, 0.2 s apart.

The live check `aStorysReply_opensItOnTheDesktopSite_withItsReplyBoxOnTheScreen` failed in the run
of 2026-12-21 10:10 (issue 340), and in reruns at different steps. A recording over DevTools showed
the reply bar move 60 px down and narrow as the story began to play, 0.4 s after the tap was asked
for, so the tap landed on the story above the box. The box never got the focus. A tap on a story
can move the viewer on to the next one, and one landing on the reactions beside the box would send
a reaction to a real person.

- Inherited from upstream: nothing. The story reply, the Messages layer and `layer_story_viewer.js`
  are the fork's own.

## Decision

The tap is asked for only once the story's video (where it has one) is playing, the box has stayed
in the same place for a second, and the box itself is what's at the middle of it. If the tap still
misses, it isn't tried again: the user taps the box.

## Options considered

Proposed by Claude, decided by Ofir:

- (1) Wait until it's settled, no retry. Chosen.
- (2) Wait until it's settled, then tap again once if the box hasn't got the focus within a second.
  Rejected. It would make the tap more reliable, but a second tap into a page that's still moving
  is the same risk: the story moving on, or a reaction sent.

## Details chosen by Claude, not yet reviewed

- A second (`SETTLE_MS`, 1000 ms) of the box at the same place, size and width. The recording's
  shift came 0.6 s after the box first showed.
- The story's video is the largest `<video>` on the screen; it has started when it isn't paused and
  its time is past 0. A story with no video waits for the box alone.
- "Nothing over it": `document.elementFromPoint` at the box's middle is the box or inside it.
- The 20 s the page has for the tap (`VIEW_MS`) is unchanged: a story that never settles gets no tap.

## Attribution

- Decision: Ofir, choosing option (1) on 2026-12-21.
- Reasoning: proposed by Claude, in option (2)'s rejection above. Ofir's own reason: the same, a
  second tap into a moving page could move the story on or send a reaction to a real person (asked
  on 2026-12-21).

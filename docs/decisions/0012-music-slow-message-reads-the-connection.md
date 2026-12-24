# 0012: The music picker reads the connection, logs it, and blames it only when it's weak

Date: 2026-12-24.

## Context

Decision 0011 gave Facebook's music panel 45 seconds to open, then had the picker say "Facebook's
music is slow on this connection" and offer Try again. That message blames the connection every time,
but a long wait can also be Facebook's: on the emulator's good connection the panel once took 20 to
25 s, and once didn't open at all (Facebook's Add music going dead for the test account after many
runs, FORK_CHANGES). Ofir asked whether the phone's own signal data could confirm that the signal is
weak.

Android gives an app, with no new permission, the cell signal's bars (0 to 4), the network's signal
strength in dBm, and its own estimate of the network's download and upload speed. None is a
measurement: a cell with full bars can still be slow. With a VPN on (Ofir's phone in the field had
one) the network in use is the VPN's: Android gives it the transports and the speed estimates of the
networks it runs over, but no signal strength of its own.

- Inherited from upstream: nothing. The share screen and its music picker are the fork's own.

## Options considered

Proposed by Claude, decided by Ofir (2026-12-24):

- (A) Log the readings in the music picker's log lines, at ♪ and when it gives up, to compare with
  the waits on the next weak-signal day. Chosen.
- (B) Choose the slow message from the readings: "slow on this connection" only when they show a weak
  or slow connection, else "Facebook's music is taking too long right now". Chosen, with A.
- (C) Time the photo's upload to Facebook from its page, and base the message on that. Not chosen.

Reason (Ofir, 2026-12-24): better usability.

## Decision

At ♪ and when the picker gives up, the app reads the connection (`ConnectionReading`,
`readConnection`) and logs it ("Music: the connection at the tap: cellular (VPN), 1 of 4 bars, …").
When the picker gives up, it says the connection is slow only if either reading was weak; otherwise
it says Facebook's music is taking too long. Try again and Edit in Facebook stay as they were.

## Details chosen by Claude, not yet reviewed

- Weak means: no connection at all; a cell signal of 1 bar; a Wi-Fi signal of -80 dBm or under; or
  an upload estimate under 1,000 kbps (the photo goes up first). A cell's dBm isn't compared (its bars
  already say it, and the range differs by technology). Readings Android doesn't give count as not
  weak, so an unknown blames nothing; so does 0 bars, Android's "none or unknown".
- With a VPN on, the kind and the speed estimates are the VPN network's own (Android's, from what it
  runs over); a VPN over both kinds, or over none Android names, is "other". Only the dBm comes from
  another network, through `ConnectivityManager.allNetworks`: the one network of the same kind, and
  none when there are two. Android keeps mobile data up beside Wi-Fi by default, so the first other
  network could be the wrong one (Joe's review of PR 377: a VPN over good Wi-Fi was read as one bar
  of mobile data indoors). Android's own call for a VPN's underlying networks is for the system only.
- The bars are the data SIM's (with two SIMs, the default is the voice SIM's).
- The reading never throws: one that can't be taken is unknown, and blames nothing.
- Either reading weak, at ♪ or at the limit, counts: the signal can change during the wait. No
  connection at the limit while the app is away counts as unknown: Android may block an app's
  network in the background (read in Android's source, not tried).
- Read on the emulator, 2026-12-24: "wifi, -50 dBm, 30000 kbps down, 12000 up", and with Wi-Fi off
  "cellular, 4 of 4 bars, 145000 kbps down, 60000 up": the bars come without any permission.

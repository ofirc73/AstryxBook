# 0008: The app needs Android 10 or newer

Date: 2026-12-22.

## Context

The app ran on Android 8.0 (API 26) and newer. On Android 8 and 9 a download needs the storage
permission, which the app declared but never asked for, so downloads failed there. Found in a code
audit by Claude (2026-12-21), not seen on a phone. Asked why those versions were checked at all, Ofir
doubted that the app should support them.

What supporting them meant:

- Chrome 138 (2025) was the last Chrome for Android 8 and 9; Chrome 139 and newer need Android 10.
- No test ran there: CI's emulators are Android 14, the local one Android 16.
- Code of their own: a second way to save a download, a second way to unlock app lock (Android 8),
  and the storage permission.
- Inherited from upstream: the old way to save a download. Added by the fork: Android 8.0 as the
  minimum, and app lock.

## Decision

The minimum is Android 10 (API 29). The code only Android 8 and 9 used is removed, the storage
permission with it.

## Options considered

Proposed by Claude, decided by Ofir:

- (1) Raise the minimum to Android 10. Chosen. Its cost: a phone on Android 8 or 9 keeps the version
  it has and gets no more updates.
- (2) Keep Android 8 and 9, and ask for the storage permission when a download needs it. Rejected.
  It was written, but its permission question was never tried on an Android 8 or 9 device.

## Details chosen by Claude, not yet reviewed

- The app says nothing about it on Android 8 and 9: Android refuses the update there.
- The WebView check at start (`MIN_WEBVIEW_MAJOR`, 80) stays: Android 10 is older than Chrome 80.
- The release signing check (`check-release-signer.sh`) starts at API 29. The keys don't change:
  Android 10 to 12L still check the release key.

## Attribution

- Decision: Ofir, choosing option (1) on 2026-12-22.
- Reasoning: the facts above were gathered by Claude. Ofir's own reason: doubt that the
  app should support versions that old, said before Claude recommended dropping them; Ofir then asked
  whether Android 10 itself is still supported, and chose it (asked on 2026-12-22; Ofir had Claude
  fill this in from the conversation).

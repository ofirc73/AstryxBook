#!/usr/bin/env bash
# Signs a release APK the way create-release.yml publishes it. tools/rotate-signing-key.ps1 runs it
# too, to sign a local build for the emulator tests, so the two can't sign differently.
#
# Usage: sign-release.sh <apksigner> <unsigned or debug-signed APK> <output APK>
#
# Environment (passwords through apksigner's env: form, never on its command line, where any
# process on the machine could read them):
#   KEYSTORE, KEY_ALIAS, KEYSTORE_PASSWORD, KEY_PASSWORD
#       The release key (K0, RSA 2048). It signs the v2 and v3.0 blocks: Android 8.0 to 12L check
#       only it, for as long as the app supports them.
#   ROTATED_KEYSTORE, ROTATED_KEYSTORE_PASSWORD   (optional)
#       The rotated key (K3, RSA 4096, issue 263's phase 1), one key in a PKCS12 keystore whose
#       one password is also the key's. With it, the v3.1 block (Android 13+) is signed by K3, and
#       the lineage proves K0 handed over to it. Without it, the APK is K0's only: what releases
#       were before the rotation, and what the rollback drill installs.
#   LINEAGE   (optional, default signing/lineage-v31.bin)
#       The K0 -> K3 lineage that `apksigner rotate` made. Public: every rotated APK carries it.
set -euo pipefail

APKSIGNER=$1
IN=$2
OUT=$3

args=(
  --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS"
  --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEY_PASSWORD
)
if [ -n "${ROTATED_KEYSTORE:-}" ]; then
  args+=(
    --next-signer --ks "$ROTATED_KEYSTORE" --ks-pass env:ROTATED_KEYSTORE_PASSWORD
    --lineage "${LINEAGE:-signing/lineage-v31.bin}"
  )
fi

# No v4 (a separate .idsig file, for streaming installs from adb or Play): none was ever published,
# and the hybrid scheme of phase 2 can't be combined with it.
"$APKSIGNER" sign "${args[@]}" --v4-signing-enabled false --out "$OUT" "$IN"
if [ ! -f "$OUT" ]; then
  echo "::error::apksigner produced no $OUT"
  exit 1
fi

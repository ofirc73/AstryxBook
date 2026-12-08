#!/usr/bin/env bash
# Fails unless the signed release APK verifies on every Android version it supports, and each
# range of versions sees exactly the expected signing certificates.
#
# Usage: check-release-signer.sh <apksigner> <apk>
#
# The release job signs with whatever keystore the KEYSTORE_FILE secret holds. Without this, a
# wrong secret (another key, a test keystore) would publish an APK that no installed phone can
# update to: Android refuses an update signed by a different key. Checking per range is what each
# Android version checks: a key rotation (issue 263) changes the key for some ranges only.
#
# The certificate lines are matched on their "certificate SHA-256 digest:" part only, because the
# label before it differs between apksigner versions: build-tools 36 prints "Signer #1", 37 prints
# "V2 Signer", "V3.0 Signer", "V3.1 Signer", "V3.2 Hybrid Classical Signer" and so on.
set -euo pipefail

APKSIGNER=$1
APK=$2

# The release key: RSA 2048, CN=Ofir Cohen, valid until 2054 (read from v1.55.4).
RELEASE_KEY=e4f4840051a26b76c3ebb6c7892aa5c34d74a6718aeb470e96d913acbbe17532

# <min API> <max API> <certificate SHA-256 digests apksigner reports for that range>
# One line per signature block a device in that range verifies: v2 (Android 8.0-8.1), v3.0
# (9-12L), v3.1 (13+, the block a key rotation uses) and v3.2 (17+, hybrid post-quantum).
# Today they all hold the one release key; a rotation edits the lines it moves (and README.md's
# "Signing certificate SHA-256", which users check their downloads against). From API 33 on,
# apksigner also lists the v3.0 block's key, so after a v3.1 rotation the 33-36 line names both the
# new key and the release key (measured with build-tools 37.0.0 on a throwaway rotation).
EXPECTED=(
  "26 27 $RELEASE_KEY"
  "28 32 $RELEASE_KEY"
  "33 36 $RELEASE_KEY"
  "37 2147483647 $RELEASE_KEY"
)

failed=0
for line in "${EXPECTED[@]}"; do
  read -r min max want <<< "$line"
  if ! out=$("$APKSIGNER" verify --print-certs --min-sdk-version "$min" --max-sdk-version "$max" \
      "$APK" 2>&1); then
    echo "$out"
    echo "::error::The APK does not verify on API $min-$max (apksigner output above)."
    failed=1
    continue
  fi
  got=$(grep -oE 'certificate SHA-256 digest: [0-9a-f]{64}' <<< "$out" | awk '{print $4}' \
    | sort -u | tr '\n' ' ' || true)
  want=$(tr ' ' '\n' <<< "$want" | sort -u | tr '\n' ' ')
  if [ "$got" != "$want" ]; then
    echo "$out"
    echo "::error::API $min-$max: signed by [${got% }], expected [${want% }]."
    failed=1
  else
    echo "API $min-$max: signed by ${got% }"
  fi
done
exit "$failed"

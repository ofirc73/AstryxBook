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
# The rotated key: RSA 4096, the same owner, valid until 2056, signed in by the release key through
# signing/lineage-v31.bin (issue 263, phase 1, 2026-12-08). Android 13+ checks it.
ROTATED_KEY=5f27e76c03e5338ff4c47177cb289a891b10145b5f77d7c61a0279fb37e04e7f

# <min API> <max API> <certificate SHA-256 digests apksigner reports for that range>
# One line per signature block a device in that range verifies: v2 (Android 8.0-8.1), v3.0
# (9-12L), v3.1 (13+, the block a key rotation uses) and v3.2 (17+, hybrid post-quantum).
# A rotation edits the lines it moves (and README.md's "Signing certificate SHA-256", which users
# check their downloads against). From API 33 on, apksigner also lists the v3.0 block's key, so
# since the v3.1 rotation the lines from 33 on name both the rotated key and the release key.
EXPECTED=(
  "26 27 $RELEASE_KEY"
  "28 32 $RELEASE_KEY"
  "33 36 $ROTATED_KEY $RELEASE_KEY"
  "37 2147483647 $ROTATED_KEY $RELEASE_KEY"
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
# The release key's rollback right was taken away on 2026-12-11 (tools/rotate-signing-key.ps1
# -RevokeRollback): every APK carries the lineage, and one with the older lineage would give it back
# (tried on the API 34 emulator), so Android 13+ would again take a K0-only update over a rotated app.
if ! lineage=$("$APKSIGNER" lineage --in "$APK" --print-certs 2>&1); then
  echo "$lineage"
  echo "::error::No signing lineage could be read from the APK."
  failed=1
else
  rollback=$(awk -v key="$RELEASE_KEY" '/certificate SHA-256 digest:/ { signer = $NF }
    /^Has rollback capability/ && signer == key { print $NF }' <<< "$lineage")
  if [ "$rollback" != "false" ]; then
    echo "$lineage"
    echo "::error::The lineage gives the release key the rollback right (got [$rollback]): sign with signing/lineage-v31.bin as committed."
    failed=1
  else
    echo "Lineage: the release key has no rollback right"
  fi
fi
exit "$failed"

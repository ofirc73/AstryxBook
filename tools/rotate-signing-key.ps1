<#
.SYNOPSIS
  Issue 263, phase 1: rotates the release signing key to a new RSA 4096 key for Android 13 and
  later. The owner runs it, once.

.DESCRIPTION
  With astryxbook-release.jks (the release key, K0) in -KeyDir, outside the repo, it:
    1. creates astryxbook-rotated.p12 there, the new key (K3): RSA 4096, valid 30 years, with K0's owner
       name. Skipped when the file is there already (a second run only checks its password),
    2. writes signing/lineage-v31.bin with `apksigner rotate`: K0 signs K3 in, keeping the
       rollback right for now (a K0-only release can still update every phone, should the rotation
       go wrong). Skipped when the file is there; either way it must go from K0 to K3,
    3. sets the GitHub secrets ROTATED_KEYSTORE_FILE and ROTATED_KEYSTORE_PASSWORD (not with
       -NoSecrets),
    4. with -RevokeRollback, takes K0's rollback right away in the lineage (`apksigner lineage
       --set-rollback false`, with K0's key), checks the result and only then replaces the file,
    5. signs the local release builds given with -Apk and -RollbackApk for the emulator tests,
       through the release job's own .github/scripts/sign-release.sh (with the lineage as it is
       then: after -RevokeRollback, the revoked one).
  Each password is asked for once and never printed; they're gone from the environment at the end.
  The lineage and the certificates' SHA-256 are public: every rotated APK carries them.

  Back up astryxbook-rotated.p12 and its password exactly like astryxbook-release.jks. Once K0's
  rollback right is revoked (after a few good releases), losing K3 means no phone on Android 13 or
  later can update the app again.

  Needs build-tools 37.0.0 (the release job's), a JDK (JAVA_HOME's keytool), and gh logged in as
  the repo's owner.

.PARAMETER KeyDir
  The folder holding astryxbook-release.jks and astryxbook-rotated.p12: ~\.signing-keys\astryxbook
  unless given. Keep it outside the repo, so no tool working in the repo sees the keys.

.PARAMETER Apk
  Local release builds (`assembleRelease "-PversionNameOverride=…"`) to sign as releases will be,
  with both keys: each is written next to it as <name>-rotated.apk.

.PARAMETER RollbackApk
  Local release builds to sign with the release key only, as releases were until now, written as
  <name>-k0.apk: the rollback drill installs one over a rotated one.

.PARAMETER NoSecrets
  Don't set the GitHub secrets (to sign test builds again only).

.PARAMETER RevokeRollback
  Takes the release key's (K0's) rollback right away in signing/lineage-v31.bin, once the rotated
  key has shipped in a few good releases (done 2026-12-11, v1.63.2 the last with it): from then on
  Android 13+ refuses an update signed by K0 alone over a rotated install. Commit the new lineage:
  an APK carrying the old one gives K0 the right back. Use with -NoSecrets (the secrets don't
  change) and, for the drill, -Apk and -RollbackApk.
#>

#requires -Version 7
param(
    [string]$KeyDir = (Join-Path $HOME '.signing-keys\astryxbook'),
    [string[]]$Apk = @(),
    [string[]]$RollbackApk = @(),
    [switch]$NoSecrets,
    [switch]$RevokeRollback
)

$ErrorActionPreference = 'Stop'
. "$PSScriptRoot\emulator.ps1" # $sdk, $gitBash, $ghRepo
$repo = Split-Path $PSScriptRoot
$releaseKs = Join-Path $KeyDir 'astryxbook-release.jks'
$rotatedKs = Join-Path $KeyDir 'astryxbook-rotated.p12'
$lineage = Join-Path $repo 'signing\lineage-v31.bin'
$checkScript = Join-Path $repo '.github\scripts\check-release-signer.sh'
$signScript = Join-Path $repo '.github\scripts\sign-release.sh'
$apksigner = Join-Path $sdk 'build-tools\37.0.0\apksigner.bat'
$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\keytool.exe' } else { 'keytool' }

foreach ($file in @($releaseKs, $apksigner) + $Apk + $RollbackApk) {
    if (-not (Test-Path $file)) { throw "Not found: $file" }
}
# The release key's certificate, as the release job's check pins it.
$releaseKey = (Select-String -Path $checkScript -Pattern '^RELEASE_KEY=([0-9a-f]{64})').Matches[0].Groups[1].Value

function Read-Secret([string]$Prompt) {
    [Net.NetworkCredential]::new('', (Read-Host -AsSecureString $Prompt)).Password
}

# The keys in a keystore (alias, owner, certificate SHA-256: nothing secret), opened with the
# password in the environment variable $PassVar; $null when the password is wrong.
function Get-Keys([string]$Keystore, [string]$PassVar) {
    $out = & $keytool -list -v -keystore $Keystore -storepass:env $PassVar 2>&1
    if ($LASTEXITCODE -ne 0) { return $null }
    $keys = @()
    foreach ($line in $out) {
        if ($line -match '^Alias name: (.+)$') {
            $keys += [pscustomobject]@{ Alias = $Matches[1]; Owner = $null; Sha256 = $null }
        } elseif ($keys -and -not $keys[-1].Owner -and $line -match '^Owner: (.+)$') {
            $keys[-1].Owner = $Matches[1]
        } elseif ($keys -and -not $keys[-1].Sha256 -and $line -match '^\s*SHA256: ([0-9A-F:]+)$') {
            $keys[-1].Sha256 = ($Matches[1] -replace ':', '').ToLower()
        }
    }
    , $keys
}

# Whether the release key opens with the password in KEY_PASSWORD: keytool signs a certificate
# request with it (written to the pipe, and dropped; it's public anyway). Checked before anything is
# made: on the owner's first run, apksigner rotate found the key's password wrong only after the new
# key existed.
function Test-KeyPassword {
    & $keytool -certreq -keystore $releaseKs -alias $env:KEY_ALIAS -storepass:env KEYSTORE_PASSWORD `
        -keypass:env KEY_PASSWORD 2>&1 | Out-Null
    $LASTEXITCODE -eq 0
}

# Each signer of a lineage, in order (its certificate's SHA-256), and whether it has the rollback
# right, from `apksigner lineage --print-certs`.
function Get-LineageRollback([string[]]$Printed) {
    $signers = [ordered]@{}
    $current = $null
    foreach ($line in $Printed) {
        if ($line -match 'certificate SHA-256 digest: ([0-9a-f]{64})') { $current = $Matches[1]; $signers[$current] = $null }
        elseif ($current -and $line -match '^Has rollback capability\s*: (true|false)') { $signers[$current] = $Matches[1] -eq 'true' }
    }
    $signers
}

# Signs $In as sign-release.sh does in the release job, to <name><suffix>.apk next to it.
function Invoke-Sign([string]$In, [string]$Suffix) {
    $out = [IO.Path]::ChangeExtension($In, $null).TrimEnd('.') + "$Suffix.apk"
    & $gitBash ($signScript -replace '\\', '/') ($apksigner -replace '\\', '/') $In $out
    if ($LASTEXITCODE -ne 0) { throw "Signing $In failed" }
    Write-Host "Signed: $out"
}

$envVars = 'KEYSTORE', 'KEY_ALIAS', 'KEYSTORE_PASSWORD', 'KEY_PASSWORD', 'ROTATED_KEYSTORE',
    'ROTATED_KEYSTORE_PASSWORD', 'LINEAGE'
try {
    $env:KEYSTORE_PASSWORD = Read-Secret 'Password of astryxbook-release.jks'
    $releaseKeys = Get-Keys $releaseKs KEYSTORE_PASSWORD
    if ($null -eq $releaseKeys) { throw 'Wrong password for astryxbook-release.jks' }
    $k0 = $releaseKeys | Where-Object Sha256 -EQ $releaseKey | Select-Object -First 1
    if (-not $k0) { throw "astryxbook-release.jks has no key with the release certificate ($releaseKey)" }
    $env:KEYSTORE = $releaseKs
    $env:KEY_ALIAS = $k0.Alias
    # A PKCS12 keystore's key has the keystore's password; asked for only when it doesn't.
    $env:KEY_PASSWORD = $env:KEYSTORE_PASSWORD
    if (-not (Test-KeyPassword)) {
        $env:KEY_PASSWORD = Read-Secret "Password of its key '$($k0.Alias)' (not the keystore's)"
        if (-not (Test-KeyPassword)) { throw "Wrong password for the key '$($k0.Alias)'" }
    }

    if (Test-Path $rotatedKs) {
        $env:ROTATED_KEYSTORE_PASSWORD = Read-Secret 'Password of astryxbook-rotated.p12'
    } else {
        $env:ROTATED_KEYSTORE_PASSWORD = Read-Secret 'A new password for astryxbook-rotated.p12 (6 characters or more)'
        if ($env:ROTATED_KEYSTORE_PASSWORD -cne (Read-Secret 'The same password again')) { throw 'The two passwords differ' }
        & $keytool -genkeypair -keystore $rotatedKs -storetype PKCS12 -alias rotated -keyalg RSA `
            -keysize 4096 -validity 10950 -dname $k0.Owner -storepass:env ROTATED_KEYSTORE_PASSWORD
        if ($LASTEXITCODE -ne 0) { throw "keytool couldn't create astryxbook-rotated.p12" }
    }
    $rotatedKeys = Get-Keys $rotatedKs ROTATED_KEYSTORE_PASSWORD
    if ($null -eq $rotatedKeys) { throw 'Wrong password for astryxbook-rotated.p12' }
    # One key: apksigner and the release job take it without naming its alias.
    if ($rotatedKeys.Count -ne 1) { throw 'astryxbook-rotated.p12 must hold exactly one key' }
    $rotatedKey = $rotatedKeys[0].Sha256
    $env:ROTATED_KEYSTORE = $rotatedKs
    $env:LINEAGE = $lineage

    if (-not (Test-Path $lineage)) {
        New-Item -ItemType Directory -Force (Split-Path $lineage) | Out-Null
        & $apksigner rotate --out $lineage `
            --old-signer --ks $releaseKs --ks-key-alias $k0.Alias --ks-pass env:KEYSTORE_PASSWORD `
            --key-pass env:KEY_PASSWORD --set-rollback true `
            --new-signer --ks $rotatedKs --ks-pass env:ROTATED_KEYSTORE_PASSWORD
        if ($LASTEXITCODE -ne 0) {
            Remove-Item $lineage -ErrorAction Ignore
            throw 'apksigner rotate failed'
        }
    }
    $chain = (& $apksigner lineage --in $lineage --print-certs 2>$null |
        Select-String 'certificate SHA-256 digest: ([0-9a-f]{64})').ForEach({ $_.Matches[0].Groups[1].Value }) -join ' '
    if ($chain -ne "$releaseKey $rotatedKey") {
        throw "signing\lineage-v31.bin goes [$chain], not from the release key to astryxbook-rotated.p12's [$rotatedKey]"
    }

    if ($RevokeRollback) {
        $revoked = "$lineage.new"
        & $apksigner lineage --in $lineage --out $revoked `
            --signer --ks $releaseKs --ks-key-alias $k0.Alias --ks-pass env:KEYSTORE_PASSWORD `
            --key-pass env:KEY_PASSWORD --set-rollback false
        if ($LASTEXITCODE -ne 0) { Remove-Item $revoked -ErrorAction Ignore; throw 'apksigner lineage failed' }
        $printed = & $apksigner lineage --in $revoked --print-certs 2>$null
        $rollback = Get-LineageRollback $printed
        if (($rollback.Keys -join ' ') -ne "$releaseKey $rotatedKey" -or $rollback[$releaseKey] -or $rollback[$rotatedKey]) {
            Remove-Item $revoked -ErrorAction Ignore
            throw "The new lineage isn't the same two keys with K0's rollback right gone: $($rollback | Out-String)"
        }
        Move-Item -Force $revoked $lineage
        Write-Host "Revoked K0's rollback right: $lineage (commit it)"
    }

    if (-not $NoSecrets) {
        [Convert]::ToBase64String([IO.File]::ReadAllBytes($rotatedKs)) | gh secret set ROTATED_KEYSTORE_FILE -R $ghRepo
        if ($LASTEXITCODE -ne 0) { throw 'gh secret set ROTATED_KEYSTORE_FILE failed' }
        $env:ROTATED_KEYSTORE_PASSWORD | gh secret set ROTATED_KEYSTORE_PASSWORD -R $ghRepo
        if ($LASTEXITCODE -ne 0) { throw 'gh secret set ROTATED_KEYSTORE_PASSWORD failed' }
        Write-Host 'Set the secrets ROTATED_KEYSTORE_FILE and ROTATED_KEYSTORE_PASSWORD.'
    }

    foreach ($file in $Apk) { Invoke-Sign $file '-rotated' }
    $env:ROTATED_KEYSTORE = $null
    foreach ($file in $RollbackApk) { Invoke-Sign $file '-k0' }
} finally {
    foreach ($name in $envVars) { Remove-Item "env:$name" -ErrorAction Ignore }
}

Write-Host ''
Write-Host "Release key (K0), Android 10-12L:  $releaseKey"
Write-Host "Rotated key (K3), Android 13+:     $rotatedKey"
Write-Host "Lineage: $lineage (public; it goes in the repo)"
Write-Host 'Now back up astryxbook-rotated.p12 and its password, exactly like astryxbook-release.jks.' -ForegroundColor Yellow

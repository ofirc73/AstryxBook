# Pester 3 (Windows PowerShell's): powershell.exe -NoProfile -Command "Invoke-Pester tools\rotate-signing-key.Tests.ps1"
# The K0 rollback revocation (2026-12-11): the signing script's reading of a lineage, and the release
# check that refuses a lineage giving the release key its rollback right back. Neither needs a key.

. "$PSScriptRoot\emulator.ps1" # $gitBash

# The script runs as soon as it's loaded (and asks for passwords): its function is taken out of it.
$script = [System.Management.Automation.Language.Parser]::ParseFile("$PSScriptRoot\rotate-signing-key.ps1", [ref]$null, [ref]$null)
$function = $script.Find({ param($node) $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq 'Get-LineageRollback' }, $true)
Invoke-Expression $function.Extent.Text

$k0 = 'e4f4840051a26b76c3ebb6c7892aa5c34d74a6718aeb470e96d913acbbe17532'
$k3 = '5f27e76c03e5338ff4c47177cb289a891b10145b5f77d7c61a0279fb37e04e7f'

# `apksigner lineage --print-certs` for K0 then K3, as build-tools 37.0.0 prints it.
function New-Printed([string]$K0Rollback) {
    @(
        "Signer #1 in lineage certificate SHA-256 digest: $k0",
        'Has installed data capability: true',
        "Has rollback capability      : $K0Rollback",
        "Signer #2 in lineage certificate SHA-256 digest: $k3",
        'Has installed data capability: true',
        'Has rollback capability      : false'
    )
}

Describe 'Get-LineageRollback' {
    It 'gives each signer in order with its rollback right' {
        $signers = Get-LineageRollback (New-Printed 'true')
        ($signers.Keys -join ' ') | Should Be "$k0 $k3"
        $signers[$k0] | Should Be $true
        $signers[$k3] | Should Be $false
    }

    It 'reads a revoked right' {
        (Get-LineageRollback (New-Printed 'false'))[$k0] | Should Be $false
    }
}

Describe 'check-release-signer.sh' {
    $dir = Join-Path ([IO.Path]::GetTempPath()) "release-signer-$PID"
    New-Item -ItemType Directory -Force $dir | Out-Null
    $check = ("$PSScriptRoot\..\.github\scripts\check-release-signer.sh" -replace '\\', '/')

    # A stand-in apksigner: each range's certificates as a release has them, and the lineage written
    # to lineage.txt next to it.
    function Invoke-Check([string]$K0Rollback) {
        (New-Printed $K0Rollback) -join "`n" | Set-Content -NoNewline (Join-Path $dir 'lineage.txt')
        $stub = @"
#!/usr/bin/env bash
case "`$1" in
  lineage) cat '$(($dir -replace '\\', '/'))/lineage.txt' ;;
  verify) [ "`$4" -ge 33 ] && echo "V3.1 Signer certificate SHA-256 digest: $k3"
          echo "V2 Signer certificate SHA-256 digest: $k0" ;;
esac
"@
        $stub -replace "`r", '' | Set-Content -NoNewline (Join-Path $dir 'apksigner')
        $out = & $gitBash $check (($dir -replace '\\', '/') + '/apksigner') 'app.apk' 2>&1
        [pscustomobject]@{ Code = $LASTEXITCODE; Out = ($out -join "`n") }
    }

    It 'passes a release whose lineage has K0 without its rollback right' {
        $result = Invoke-Check 'false'
        $result.Out | Should Match 'the release key has no rollback right'
        $result.Code | Should Be 0
    }

    It 'fails a release carrying the older lineage' {
        $result = Invoke-Check 'true'
        $result.Out | Should Match 'gives the release key the rollback right'
        $result.Code | Should Be 1
    }

    Remove-Item -Recurse -Force $dir
}

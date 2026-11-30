# Pester tests for tools/canary-run.ps1 (Pester 3.x, the Windows inbox version).
# Run with: powershell.exe -Command "Invoke-Pester tools\canary-run.Tests.ps1"

. "$PSScriptRoot\canary-run.ps1"

Describe 'Get-LongGaps' {

    It 'gives a gap every earlier run had too' {
        $long = @(Get-LongGaps @('[ads] no ad') @("[ads] no ad`n", "[x] y`n[ads] no ad`n"))
        $long.Count | Should Be 1
        $long[0]    | Should Be '[ads] no ad'
    }

    It 'leaves out a gap an earlier run checked' {
        @(Get-LongGaps @('[ads] no ad') @("[ads] no ad`n", "[x] y`n")).Count | Should Be 0
    }

    It 'leaves out a gap when an earlier run had no gaps at all (an empty file)' {
        # Regression: the empty file's text was $null and .Contains threw.
        $empty = Join-Path $TestDrive 'empty.txt'
        Set-Content $empty -Value @()
        @(Get-LongGaps @('[ads] no ad') @("[ads] no ad`n", "$(Get-Content $empty -Raw)")).Count | Should Be 0
    }

}

# Pester tests for tools/canary-run.ps1 (Pester 3.x, the Windows inbox version).
# Run with: powershell.exe -Command "Invoke-Pester tools\canary-run.Tests.ps1"

. "$PSScriptRoot\canary-run.ps1"

Describe 'Get-Repeated' {

    It 'gives a gap every earlier run had too' {
        $long = @(Get-Repeated @('[ads] no ad') @("[ads] no ad`n", "[x] y`n[ads] no ad`n"))
        $long.Count | Should Be 1
        $long[0]    | Should Be '[ads] no ad'
    }

    It 'leaves out a gap an earlier run checked' {
        @(Get-Repeated @('[ads] no ad') @("[ads] no ad`n", "[x] y`n")).Count | Should Be 0
    }

    It 'leaves out a gap when an earlier run had no gaps at all (an empty file)' {
        # Regression: the empty file's text was $null and .Contains threw.
        $empty = Join-Path $TestDrive 'empty.txt'
        Set-Content $empty -Value @()
        @(Get-Repeated @('[ads] no ad') @("[ads] no ad`n", "$(Get-Content $empty -Raw)")).Count | Should Be 0
    }

    It 'matches a note by its key, whatever its text says this run' {
        $long = @(Get-Repeated @('[page-reload] the feed never loaded within 30 s (/ buttons=0): reloaded once') @(
            "[page-reload] Notifications never loaded within 30 s (/notifications buttons=3): reloaded once`n",
            "[copy-second-hold] holding a post's text copied it only the second time`n[page-reload] the feed never loaded`n"))
        $long.Count | Should Be 1
    }

}

Describe 'Save-RunItems and Get-RepeatedReports' {

    function New-Repeats {
        @(
            @{ Prefix = 'CANARY GAP: '; Dir = (Join-Path $TestDrive 'gaps'); Runs = 3 }
            @{ Prefix = 'CANARY NOTE: '; Dir = (Join-Path $TestDrive 'notes'); Runs = 2 }
        ) | ForEach-Object { New-Item -ItemType Directory -Force $_.Dir | Out-Null; $_ }
    }

    $run = @('com.astryx.book.LiveFacebookCanaryTest:.', 'CANARY NOTE: [copy-second-hold] copied only the second time',
        'CANARY GAP: [ads] no ad', 'OK (63 tests)')

    It "keeps each kind's lines without their prefix, only for a run where the checks ran" {
        $repeats = New-Repeats
        Save-RunItems $repeats $run '2026-12-09_1130' $false
        $repeats[1].Items | Should Be '[copy-second-hold] copied only the second time'
        Test-Path (Join-Path $repeats[1].Dir '2026-12-09_1130.txt') | Should Be $false
        Save-RunItems $repeats $run '2026-12-10_1130' $true
        Get-Content (Join-Path $repeats[0].Dir '2026-12-10_1130.txt') | Should Be '[ads] no ad'
    }

    It 'reports a note repeated in its runs, and says nothing for a kind without enough runs kept' {
        $repeats = New-Repeats
        Save-RunItems $repeats $run '2026-12-09_1130' $true
        Save-RunItems $repeats $run '2026-12-10_1130' $true
        $reports = @(Get-RepeatedReports $repeats '2026-12-10_1130')
        $reports.Count | Should Be 1   # the gaps need 3 runs, 2 are kept
        $reports[0].Repeat.Prefix | Should Be 'CANARY NOTE: '
        $reports[0].Long | Should Be '[copy-second-hold] copied only the second time'
    }

    It 'reports nothing repeated once a run has no such note (its issue closes)' {
        $repeats = New-Repeats
        Save-RunItems $repeats $run '2026-12-09_1130' $true
        Save-RunItems $repeats @('OK (63 tests)') '2026-12-10_1130' $true
        $reports = @(Get-RepeatedReports $repeats '2026-12-10_1130')
        $reports.Count | Should Be 1
        $reports[0].Long.Count | Should Be 0
    }

}

Describe 'Get-StandbyMinutes' {

    $start = [datetime]'2026-12-02 09:00'
    $end = [datetime]'2026-12-02 09:40'
    function Event([string]$At, [int]$Id) { [pscustomobject]@{ TimeCreated = [datetime]"2026-12-02 $At"; Id = $Id } }

    It 'counts the whole run when the PC was asleep before it and woke after it (2026-12-02)' {
        Get-StandbyMinutes @((Event '10:40' 507), (Event '08:54' 506)) $start $end | Should Be 40
    }

    It 'counts nothing when the PC woke before the run' {
        Get-StandbyMinutes @((Event '08:54' 506), (Event '08:58' 507)) $start $end | Should Be 0
    }

    It 'counts the standby inside the run, a sleep running past its end included' {
        $events = @((Event '09:10' 506), (Event '09:15' 507), (Event '09:30' 506))
        Get-StandbyMinutes $events $start $end | Should Be 15
    }

    It 'counts nothing without events' {
        Get-StandbyMinutes @() $start $end | Should Be 0
    }

}

Describe 'Test-AttachFailed' {

    It "is true when the app's process never attached (the 2026-12-11 run's output)" {
        $output = "INSTRUMENTATION_RESULT: longMsg=Process ProcessRecord{73ff5db 3531:com.astryx.book.test/u0a218} failed to attach`n" +
            "INSTRUMENTATION_RESULT: shortMsg=failed to attach`nINSTRUMENTATION_CODE: 0"
        Test-AttachFailed $output | Should Be $true
    }

    It 'is false when the checks ran, passing or failing' {
        Test-AttachFailed "....`nOK (63 tests)" | Should Be $false
        Test-AttachFailed "..E`nTests run: 63,  Failures: 2" | Should Be $false
    }
}

Describe 'Get-ChecksFailure' {

    It 'says nothing when the checks passed' {
        Get-ChecksFailure "....`nOK (58 tests)" | Should Be ''
    }

    It 'lists the failing checks and their messages, without stack traces' {
        $output = "Error in aCheck(com.astryx.book.LiveFacebookCanaryTest):`njava.lang.AssertionError: it broke`n" +
            "`tat org.junit.Assert.fail(Assert.java:89)`nTests run: 58,  Failures: 1"
        Get-ChecksFailure $output | Should Be ("Error in aCheck(com.astryx.book.LiveFacebookCanaryTest):`n" +
            "java.lang.AssertionError: it broke`nTests run: 58,  Failures: 1")
    }

    It 'lists an assertEquals failure''s message too (2026-12-25)' {
        $output = "Error in aCheck(com.astryx.book.LiveFacebookCanaryTest):`n" +
            "org.junit.ComparisonFailure: the reel back has its start missing expected:<[tru]e> but was:<[fals]e>`n" +
            "`tat org.junit.Assert.assertEquals(Assert.java:117)`nTests run: 65,  Failures: 1"
        Get-ChecksFailure $output | Should Be ("Error in aCheck(com.astryx.book.LiveFacebookCanaryTest):`n" +
            "org.junit.ComparisonFailure: the reel back has its start missing expected:<[tru]e> but was:<[fals]e>`n" +
            "Tests run: 65,  Failures: 1")
    }

    It 'says the app is logged out in one line, not every check (2026-12-04)' {
        $one = "Error in aCheck(com.astryx.book.LiveFacebookCanaryTest):`n" +
            "java.lang.AssertionError: Not logged in to Facebook: log in in the debug app first`n"
        $said = Get-ChecksFailure ($one * 3 + 'Tests run: 3,  Failures: 3')
        $said | Should Match '^The debug app on the emulator is not logged in to Facebook'
        $said | Should Not Match 'Error in'
    }

    It 'says a session Facebook ended in one line too, with the counts (2026-12-21)' {
        $one = "Error in aCheck(com.astryx.book.LiveFacebookCanaryTest):`n" +
            "java.lang.AssertionError: Facebook session expired: log in again (FB_TEST_COOKIES) (`"/?wtsid=`")`n" +
            "Error in another(com.astryx.book.LiveFacebookCanaryTest):`n" +
            "java.lang.AssertionError: story_layout.js never laid out the story editor`n"
        $said = Get-ChecksFailure ($one * 32 + 'Tests run: 64,  Failures: 64')
        $said | Should Match '^The debug app on the emulator is not logged in to Facebook'
        $said | Should Match "`nTests run: 64,  Failures: 64$"
        $said | Should Not Match 'Error in'
    }

    It 'says there was no result when the runner gave none' {
        Get-ChecksFailure '' | Should Be 'No test result (see the log on the PC)'
    }

}

Describe 'Get-Shortened' {

    It 'keeps a text that fits' {
        Get-Shortened "one`ntwo" 7 | Should Be "one`ntwo"
    }

    It "cuts a longer one at a line's end and says how many lines it left out" {
        Get-Shortened "one`ntwo`nthree`nfour" 9 | Should Be "one`ntwo`n... and 2 more lines (in the log on the PC)"
    }

    It "keeps a run's long failure list under GitHub's 65,536 characters (2026-12-21: 42,000)" {
        $text = ("Error in aCheck(com.astryx.book.LiveFacebookCanaryTest):`n" + ('x' * 300) + "`n") * 300
        $said = Get-Shortened $text 60000
        $said.Length | Should BeLessThan 60100
        $said | Should Match 'more lines \(in the log on the PC\)$'
    }

}

Describe 'Get-DailySkipReason' {

    $now = [datetime]'2026-12-08 11:45'

    It 'runs the first time after its time' {
        Get-DailySkipReason $now '11:30' '2026-12-07' | Should Be $null
    }

    It 'runs on a PC that never ran it' {
        Get-DailySkipReason $now '11:30' '' | Should Be $null
    }

    It 'runs once a day' {
        Get-DailySkipReason $now '11:30' '2026-12-08' | Should Be 'it already ran today'
    }

    It 'waits for its time (an unlock in the morning)' {
        Get-DailySkipReason ([datetime]'2026-12-08 09:10') '11:30' '2026-12-07' | Should Be "it's before 11:30"
    }

}

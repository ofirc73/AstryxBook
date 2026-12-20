# 0004: A docs-only PR skips CI's build, lint and tests, shown as skipped

Date: 2026-12-20.

## Context

`ci.yml` ran in full on every PR, about 20 minutes of lint, build, six emulator test parts and
the release launch check, even for one sentence in a `.md` (PRs 342 and 343 that day). Only the
release (`create-release.yml`, pushes to `main`) skipped docs, through `paths-ignore`. The same
filter on `ci.yml` doesn't work here: `main`'s ruleset requires the checks `build`,
`Android Lint` and `instrumented-tests`, and a workflow that never starts never reports them, so
the PR could never be merged. (gpx-editor skips its PR check with a plain `paths-ignore`, which
works only because its `main` requires no checks.)

- Inherited from upstream: nothing. Materialbook's CI has no such skip; `ci.yml`, its required
  checks and the coverage workflow are the fork's own.

## Decision

A first job in `ci.yml`, `changes` ("Changed files"), lists the PR's files: its merge commit
against the first parent, the base branch. The heavy jobs (`android-lint`, `build`, the six
`instrumented-shard` parts, `release-launch` through `build`, and the `instrumented-tests`
summary) run only when a file is outside the skip list. Otherwise they're left out by their
`if:`, and GitHub shows them as **Skipped**. A skipped required check doesn't block the merge.
`coverage.yml` makes no report for a CI run whose build was skipped.

## Options considered

Proposed by Claude, decided by Ofir:

- (A) A changes job inside `ci.yml`, with the heavy jobs gated on it. Chosen.
- (B) A second "docs" workflow that runs only for docs paths and reports jobs with the same three
  names, passing at once. Rejected: two files would have to keep their job names in step, and a
  PR that touches docs and code would run both.

Within (A), Claude first proposed that `instrumented-tests` pass on purpose when its parts were
skipped. Ofir rejected that: a docs-only PR's checks show as skipped, never as passed.

## Details proposed by Claude, approved by Ofir with the plan

- The skip list: `*.md` anywhere, `docs/`, `tools/`, `.claude/`, `LICENSE`. None of these is in
  the app or its tests: CI doesn't run `tools/`' scripts or their Pester tests, and the two
  `Readme.md` files under `app/src/test/` are notes nothing reads. Unlike the release's list,
  workflows and scripts (`.github/`) and tests (`app/src/test/`, `app/src/androidTest/`) always run
  CI, and so do `fastlane/` and `assets/`.
- Fail-safe: a run that isn't a PR (the release's `workflow_call`, a run by hand) runs everything,
  and so does a PR whose files can't be read. If `changes` itself fails, `instrumented-tests` runs
  and fails, so a broken `changes` job can't let a PR through with `build` and `Android Lint`
  skipped.
- The coverage report is skipped when the triggering run's `build` job (`ci / build` in a release
  run) was skipped. If that can't be read, the report is made, as before.

## Chosen by Claude during the work, not yet reviewed

- The plan read the PR's files through GitHub's API (`pulls/<n>/files`). That needs
  `pull-requests: read`, which the release's call of `ci.yml` doesn't grant, and a job asking for
  more than its caller gives fails to start. So `changes` uses git instead (`git diff --no-renames`
  of the PR's merge commit against its first parent, a checkout two commits deep), which needs only
  the `contents: read` the workflow has. `--no-renames` lists a renamed file under both names, so
  moving app code into `docs/` still runs CI.

## Attribution

- Decision (A over B): Ofir. His reason: one file. Everything stays in `ci.yml`, with no second
  workflow whose job names must be kept in step with it (asked on 2026-12-20).
- Skipped rather than passed: Ofir. His reason: "marking the tests as a pass is misleading".
- The skip list, the fail-safes and the coverage gate: proposed by Claude, approved by Ofir with
  the plan, 2026-12-20.

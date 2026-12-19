# 0001: Clashes between the authorship section and existing rules

Date: 2026-12-19. Decided by Ofir, one clash at a time, from options Claude laid out.
Brief: `docs/briefs/authorship-provenance.md`.

## Context

Ofir's "Authorship and provenance (Astryxbook)" section was appended to `CLAUDE.md` verbatim
(PR 338), with its clashes against the existing rules listed and not resolved. Ofir then resolved
them. In each option Claude offered, the first was Claude's recommendation; Ofir chose that one every
time. Ofir gave no reasons of his own, so the reasons below are Claude's from the options, marked
as such.

## 1. Which change log

- Options: (a) `FORK_CHANGES.md`, new entries dated, with their files and brief or decision record;
  (b) both, a new `CHANGES-FROM-UPSTREAM.md` as a dated index over `FORK_CHANGES.md`; (c) one log
  rewritten into dated entries.
- Chosen: (a). `CHANGES-FROM-UPSTREAM.md` is not created. Older entries stay as they are.
- Why: Reason: TODO (Ofir). Claude's: nothing is logged twice, and the 2,200-line log and its links
  stay. Ofir had also picked this earlier the same day, before asking for the section verbatim.

## 2. LICENSE's copyright lines

- Inherited from upstream: GPL-3.0's text and, in its sample notice, the lines "Nobook ...
  Copyright (C) 2025 ycngmn" and "Materialbook ... Copyright (C) 2025 eepiemi".
- Added by us: on 2026-10-09 (commit 23af2eb) those two lines were replaced with an Astryxbook line
  crediting both as "Based on ...".
- Options: (a) restore upstream's lines word for word and add the Astryxbook lines under them;
  (b) keep our wording, with a dated exception in the rule; (c) LICENSE byte for byte upstream's,
  our copyright only in `NOTICE.md` and the README.
- Chosen: (a). Additions to LICENSE are allowed; changing or removing upstream's lines is not, and
  an upstream change to LICENSE comes in as it is.
- Why: Reason: TODO (Ofir). Claude's: upstream's notice is kept exactly, and LICENSE still names
  this fork's author.

## 3. How PRs merge

- Before: squash merges (Ofir's request of 2026-11-10), one commit per PR on `main`.
- Options: (a) merge commits; (b) keep squash, the 2026-11-10 request counting as "unless I ask";
  (c) rebase merges.
- Chosen: (a), from the next PR on (PR 338 had already merged squashed).
- Why: Reason: TODO (Ofir). Claude's: each commit, Ofir's and Claude's, lands on `main` as written,
  with its author and trailer. Rebase merges were set aside because GitHub rewrites each commit.
- Consequence: auto-versioning reads every commit's prefix since the last tag, so one `feat:`
  commit in a PR makes a minor release.

## 4. Where briefs and decisions go

- Before: no `docs/` folder; reasons were in `CLAUDE.md`, `FORK_CHANGES.md` and the PRs' Human
  decisions sections.
- Options: (a) create `docs/briefs/` and `docs/decisions/` and start with this task; (b) the same,
  from the next task; (c) no folders, the global rules not applying here.
- Chosen: (a). Earlier decisions aren't backfilled.
- Why: Reason: TODO (Ofir).

## 5. Where a new file's header goes

- The header is `Astryxbook, <year the file is written>` (Ofir's text and choice, the same day).
- Options: (a) its own first comment line, after a shebang or `<?xml?>` line, any description
  comment after it; no header in Markdown or in files that can't hold a comment; (b) the same, and
  a hidden comment in Markdown too; (c) inside a description comment's first line.
- Chosen: (a).
- Why: Reason: TODO (Ofir). Claude's: easy to find, and a saved brief stays verbatim.

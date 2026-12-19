# 0002: Stop at decision points

Date: 2026-12-19. The written rule, in Ofir's global rules file outside this repo, dates from
2026-12-19 too. Before that, Claude often presented options with a recommendation informally, but
those choices weren't recorded.

## Context

Ofir's global rules state their goal as keeping "a clear, honest record of the human design
decisions in each project, so the human authorship of the code can be shown later if it ever
matters". This rule is how such decisions get made and recorded while Claude does the work.

- Inherited from upstream: nothing. Materialbook has no such rule; this is the fork's own way of
  working.

## Decision

When a brief leaves a real design choice open (architecture, data model, UX behaviour, library
choice, a non-obvious tradeoff), Claude stops and presents 2-3 options with their tradeoffs and its
recommendation, waits for Ofir's choice, then writes it in a decision record in `docs/decisions/`
(record 0001, decision 4).

- Not for routine implementation details, naming, or choices the brief already settles. When unsure
  whether something is a real decision, Claude asks briefly.
- Never staged: an obvious choice isn't presented as options just to create a record.
- A choice Claude makes on its own is marked in its record as "chosen by Claude, not yet reviewed".

## Options considered

Proposed by Claude (claude.ai chat), decided by Ofir:

- (a) Claude decides on its own, marks the record "chosen by Claude, not yet reviewed", and lists
  open decisions in the PR. Briefly adopted, then reverted.
- (b) Hybrid: stop when Ofir is present, decide-and-mark when running unattended. Rejected.
- (c) Stop at real design choices with 2-3 options and a recommendation. Chosen, since it matches
  how we already work.

## Attribution

- Decision: Ofir.
- Reasoning: Ofir. It matches how we already work: Claude usually presents options with a
  recommendation, and Ofir preferred keeping that over Claude deciding alone.
- Reasoning: proposed by Claude, adopted by Ofir. Picking among options leaves a record that the
  direction was a person's, and stopping only at real choices keeps the work moving and the records
  meaningful.

## First use

On 2026-12-19 the five clashes between the authorship section and the existing rules were resolved
this way, one at a time: options with tradeoffs, Claude's recommendation first, Ofir's choice, then
record 0001.

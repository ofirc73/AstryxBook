# 0002: Stop at decision points

Date: 2026-12-19 (this record). The rule itself is older: it's in Ofir's global rules file, outside
this repo, which has no history to date it. When it started: TODO (Ofir).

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

Not recorded. TODO (Ofir).

## Attribution

- Decision: Ofir.
- Reasoning: TODO (Ofir). What's on record so far: the global rules' goal (quoted in Context), and
  Ofir's reason for decision 4 in record 0001, which names "stopping at decision points" among the
  first choices to be recorded and says decision records "capture the options and [his] choice, which
  is what establishes human authorship".

## First use

On 2026-12-19 the five clashes between the authorship section and the existing rules were resolved
this way, one at a time: options with tradeoffs, Claude's recommendation first, Ofir's choice, then
record 0001.

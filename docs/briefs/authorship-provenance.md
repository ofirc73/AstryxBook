update the project's claude.md with the following

Append the attached section to the end of CLAUDE.md. Don't change existing content.
Before committing, check for conflicts with existing rules (commit conventions,
merge strategy, docs locations) and list them for me instead of resolving them yourself.

---

# Authorship and provenance (Astryxbook)

Follow the global authorship rules. Additions for this repo:

This is a fork of Materialbook. Upstream code belongs to its original authors under the upstream license.

- Before any work that touches licensing, read `LICENSE` and tell me which license applies.
- Never remove or change upstream copyright notices, license headers, or the `LICENSE` file.
- Keep a `CHANGES-FROM-UPSTREAM.md` file at the repo root. For each feature or significant change
  (for example picture-in-picture, the ads-removed variant), add a dated entry: what changed,
  which files, and the brief or decision record it came from. Create the file if missing.
- New files we write get a short header naming this project and the year.
  Ask me once for the exact header text, then reuse it.
- In decision records, distinguish clearly between what we inherited from upstream and what we added.

---

Note (2026-12-19): saved after the task had started (the briefs folder didn't exist yet). The first
line is Ofir's message; the next three lines are the instructions he pasted later (after "did you:");
below the first rule is the attached file `astryxbook-CLAUDE.md`, unchanged. Scope change, same day:
Ofir resolved the five clashes with existing rules, see `docs/decisions/0001-authorship-clashes.md`.

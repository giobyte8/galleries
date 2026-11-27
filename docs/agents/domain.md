# Domain Docs

How the engineering skills should consume this repo's domain documentation
when exploring the codebase.

## Before exploring, read these

- `GLOSSARY.md` at the repo root.
- Relevant decisions in `docs/adr/`.

If either is absent, proceed silently. Do not suggest creating them upfront;
the `/domain-modeling` skill creates them when terms or decisions are resolved.

## File structure

This is a single-context repo:

- `GLOSSARY.md`: shared domain vocabulary.
- `docs/adr/`: architecture decision records.

## Use the glossary's vocabulary

When naming a domain concept in an issue title, refactor proposal, hypothesis,
or test name, use the term defined in `GLOSSARY.md`, not a synonym it avoids.

If a concept is missing, reconsider whether it belongs in the project's
language or note the gap for `/domain-modeling`.

## Flag ADR conflicts

If your output contradicts an existing ADR, surface the conflict explicitly
rather than silently overriding it.

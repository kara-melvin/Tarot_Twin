# Sessions

Rules that keep one session's context small. A session that passes about 200k tokens starts to forget and contradict what it read early on.

## One ticket, one session

- Start a new session for each ticket. Do not carry on into the next ticket when one is finished.
- A ticket is sized to be built, tested and reviewed in one session. If it is not, see **When a ticket is too big** below.
- Design work (grilling, specs, splitting tickets) and building happen in separate sessions.

## Keep the context small

- **Quiet builds.** Run `./gradlew test -q --console=plain` (and the same flags for `e2e`). A passing run prints nothing. On a failure, read the failing test's file in `core/build/test-results/` or `app/build/test-results/`; do not rerun with more output.
- **Read parts, not wholes.** Read the sections of `docs/compose.md`, the spec (#1) and the visual spec (#18) that the ticket touches. Search for a symbol before opening its file.
- **Subagents for wide reading.** Use one to explore unfamiliar code or to review the finished work; only its conclusion comes back.
- **No pasted logs.** Send long command output to a file in the scratchpad and search it.

## When a ticket is too big

The signs: the session has compacted, `/context` shows more than about 150k tokens, or less than half the acceptance criteria are met at that point.

1. Stop at the next commit where the tests pass.
2. Comment on the ticket: which acceptance criteria are met, and which are left.
3. Tell the person, and propose a new ticket for what is left, blocked by this one. Do not push on in the same session.

## Before a session ends

The next session starts with nothing but the repo and the tracker. Anything it needs goes into one of them:

- progress and open questions: a comment on the ticket or the pull request
- a decision: an ADR, or the ticket if it is small
- a new term: `GLOSSARY.md`
- something learned about Compose or this container: `docs/compose.md`

Use `/handoff` only when work must stop part-way through and none of those fit.

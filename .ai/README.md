# Shared Agent Memory

This directory is the version-controlled handoff point for coding agents working in VISION. It records project context, verified current state, meaningful changes, tasks, durable decisions, and the latest continuation notes. It is not a substitute for source code, tests, Git history, or communication about live conflicts.

## Source-of-truth order

1. Current source, tests, and `git status` determine what is implemented and what is modified.
2. [Project context](PROJECT_CONTEXT.md) describes stable architecture and conventions.
3. [Current state](CURRENT_STATE.md) summarizes verified implementation and known uncertainty.
4. [Tasks](TASKS.md) tracks work; [decisions](DECISIONS.md) records durable choices.
5. [Changelog](CHANGELOG.md) and [handoff](HANDOFF.md) provide recent history and next-step context.

Read the root [`AGENTS.md`](../AGENTS.md) for the required start/end workflow. Copilot is pointed to it by [`.github/copilot-instructions.md`](../.github/copilot-instructions.md). Antigravity loads repository-root `AGENTS.md` as a workspace rule; a second Antigravity-specific memory is intentionally not maintained.

## Updating the records

- Keep stable architecture in `PROJECT_CONTEXT.md`; do not turn it into an activity log.
- Update `CURRENT_STATE.md` only when implementation or verification status changes. Use `COMPLETE`, `IN PROGRESS`, `PENDING`, `BLOCKED`, or `NEEDS VERIFICATION` and explain evidence or uncertainty.
- Append meaningful, concise entries to `CHANGELOG.md`; include date/time, agent, task, files, change, and checks.
- Keep `TASKS.md` actionable, with IDs, priorities, status, owner, relevant files, dependencies, and acceptance criteria. Remove stale entries rather than duplicating completed work.
- Record durable choices and trade-offs in `DECISIONS.md`; do not silently reverse an earlier decision.
- Replace `HANDOFF.md` after meaningful work. Archive an older handoff under [`sessions/`](sessions/README.md) only if it preserves context useful to future work.
- Never include secrets, personal information, temporary logs, or unverified claims.

All paths in these records are repository-relative unless stated otherwise.

## Start session prompt

```text
Synchronize with the project's shared AI memory.

Read AGENTS.md and the relevant documentation inside .ai/.

Inspect the latest Git changes and repository status.

Understand the current implementation, previous agent activity,
pending tasks, unfinished work, and architectural decisions.

Summarize the current project state before starting implementation.

Do not modify code until you understand the existing implementation.
```

## End session prompt

```text
Prepare a complete agent handoff.

Inspect your actual code changes, Git diff, and test results.

Update the shared AI memory documents to reflect the latest state.

Record meaningful changes, completed tasks, incomplete work,
known issues, and technical decisions.

Update HANDOFF.md with actionable instructions for the next agent.

Do not claim untested functionality works.

Preserve unrelated changes and never overwrite another agent's work.
```

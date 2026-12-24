# Repository Agent Instructions

This repository's shared agent memory is maintained in [`.ai/`](.ai/README.md). These instructions are the central workflow for GitHub Copilot, Google Antigravity, and other coding agents. Do not create a competing project-memory system.

## Before starting any task

1. Read this file and [`.ai/README.md`](.ai/README.md).
2. Read [`.ai/PROJECT_CONTEXT.md`](.ai/PROJECT_CONTEXT.md), [`.ai/CURRENT_STATE.md`](.ai/CURRENT_STATE.md), [`.ai/DECISIONS.md`](.ai/DECISIONS.md), and [`.ai/HANDOFF.md`](.ai/HANDOFF.md).
3. Review relevant entries in [`.ai/TASKS.md`](.ai/TASKS.md) and relevant archived notes under [`.ai/sessions/`](.ai/sessions/README.md), if any.
4. Inspect `git status`, the recent commit history, and the actual source/tests related to the request.
5. Reconcile the written handoff with the working tree. Documentation is context, not proof: source code, test output, and Git state are authoritative.
6. Before editing, identify uncommitted or overlapping work and check whether an established decision in `.ai/DECISIONS.md` applies. If the task conflicts with another agent's apparent work, stop and document or raise the conflict instead of guessing.

Do not begin implementation until you understand the relevant existing behavior and pending work. For a narrowly scoped emergency or user-directed exception, explain the exception in the handoff.

## After meaningful work

1. Review the actual changed files, `git diff`, `git diff --check`, and `git status`.
2. Run the smallest relevant tests or checks. Record the exact commands and outcomes; explicitly state when checks were not run.
3. Update `.ai/CURRENT_STATE.md` when implementation or verification status changed.
4. Append a concise, dated entry to `.ai/CHANGELOG.md` for meaningful work.
5. Update `.ai/TASKS.md` to reflect task status and acceptance criteria; do not keep stale or duplicate completed work.
6. Add or amend `.ai/DECISIONS.md` only for durable technical or workflow decisions.
7. Replace `.ai/HANDOFF.md` with the latest actionable handoff. Archive the prior handoff in `.ai/sessions/` only when it contains useful context that would otherwise be lost.
8. Report changed files and checks actually performed. Never state that untested behavior works.

Keep records factual and incremental. Do not put credentials, API keys, personal information, temporary logs, or generated artifacts in `.ai/`.

## Change safety and coordination

- Inspect Git status before editing. Never overwrite, reset, discard, stash, or revert another agent's uncommitted changes.
- Preserve unrelated user changes. Stage and edit only files required by the assigned task.
- Do not infer that a handoff's work is committed. Verify it in the current checkout and history.
- For concurrent agent work, prefer separate branches or Git worktrees. Communicate the exact files and scope being changed.
- If shared memory files were concurrently edited or conflict during a merge, preserve both accounts of the work and ask for resolution; do not silently choose one.
- A commit on one branch is not automatically visible to another branch or checkout. Synchronize by reviewing and merging/cherry-picking through the user's normal Git workflow.

## Project conventions

- Keep changes surgical and follow the existing Kotlin, Jetpack Compose, and Gradle Kotlin DSL patterns.
- Preserve existing app behavior and UI unless the task specifically requests a change.
- Read relevant source and tests before modifying them; add focused tests for behavior introduced or fixed.
- Use the repository's documented Gradle wrapper commands. Do not expose local configuration or secrets.
- Treat `README.md` as project-facing documentation and `.ai/` as agent handoff/state; update the appropriate one without duplicating long-term content.

## Agent integrations

- GitHub Copilot receives this workflow through [`.github/copilot-instructions.md`](.github/copilot-instructions.md), which points back here and to `.ai/`.
- Google Antigravity discovers repository-root `AGENTS.md` as a workspace rule. No separate Antigravity memory is needed. See the [Antigravity rules documentation](https://antigravity.google/docs/rules/).
- Keep agent-specific files as short entry points; the `.ai/` documents and this file remain the shared source of truth.

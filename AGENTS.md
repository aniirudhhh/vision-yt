# Repository Agent Instructions

This file is the repository's shared agent workflow. The root `.ai/` directory is ignored by Git and contains optional local-only notes; it may be absent in fresh checkouts. Never depend on it for contributor instructions or stage/commit its contents.

## Before starting any task

1. Read this file.
2. If `.ai/README.md` exists locally, consult relevant notes as optional context.
3. Inspect `git status`, recent commit history, and the actual source/tests related to the request.
4. Reconcile optional local notes with the working tree. Source, tests, and Git state are authoritative.
5. Before editing, identify uncommitted or overlapping work. If the task conflicts with another agent's apparent work, stop and ask rather than guessing.

Do not begin implementation until you understand the relevant existing behavior and pending work. For a narrowly scoped emergency or user-directed exception, explain the exception in the handoff.

## After meaningful work

1. Review the actual changed files, `git diff`, `git diff --check`, and `git status`.
2. Run the smallest relevant tests or checks. Record the exact commands and outcomes; explicitly state when checks were not run.
3. If local `.ai/` notes exist, update them when implementation or verification status changes. Keep them ignored and local; do not create them in a fresh checkout.
4. Report changed files and checks actually performed. Never state that untested behavior works.

Keep records factual and incremental. Do not put credentials, API keys, personal information, temporary logs, or generated artifacts in `.ai/`.

## Change safety and coordination

- Inspect Git status before editing. Never overwrite, reset, discard, stash, or revert another agent's uncommitted changes.
- Preserve unrelated user changes. Stage and edit only files required by the assigned task.
- Do not infer that a handoff's work is committed. Verify it in the current checkout and history.
- For concurrent agent work, prefer separate branches or Git worktrees. Communicate the exact files and scope being changed.
- If local notes are concurrently edited or conflict during a merge, preserve both accounts and ask for resolution; do not silently choose one.
- A commit on one branch is not automatically visible to another branch or checkout. Synchronize by reviewing and merging/cherry-picking through the user's normal Git workflow.

## Project conventions

- Keep changes surgical and follow the existing Kotlin, Jetpack Compose, and Gradle Kotlin DSL patterns.
- Preserve existing app behavior and UI unless the task specifically requests a change.
- Read relevant source and tests before modifying them; add focused tests for behavior introduced or fixed.
- Use the repository's documented Gradle wrapper commands. Do not expose local configuration or secrets.
- Treat `README.md` as project-facing documentation. Do not put required contributor guidance in local-only notes.

## Agent integrations

- GitHub Copilot receives this workflow through [`.github/copilot-instructions.md`](.github/copilot-instructions.md).
- Google Antigravity discovers repository-root `AGENTS.md` as a workspace rule. No separate Antigravity memory is needed. See the [Antigravity rules documentation](https://antigravity.google/docs/rules/).
- Keep agent-specific files as short entry points; this file remains the shared source of truth.

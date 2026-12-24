# Architectural and Workflow Decisions

Record durable choices with context and trade-offs. Do not use this file as a task log.

## ADR-001 — Keep one shared agent memory in the repository

- **Date:** 2026-12-24
- **Status:** Accepted
- **Context:** Copilot and Google Antigravity need to hand off work through version-controlled project context without relying on agent-specific chat history.
- **Decision:** Keep shared project context and state in `.ai/`, with root `AGENTS.md` as the central workflow. `.github/copilot-instructions.md` is a short Copilot entry point. Antigravity discovers root `AGENTS.md` as a workspace rule, so no separate Antigravity memory/configuration is maintained.
- **Alternatives considered:** Duplicate the protocol in each agent's config; maintain separate per-agent notes; add custom synchronization automation.
- **Reason:** A single repo-owned source reduces drift, works through ordinary Git branches/worktrees, and avoids unsupported synchronization assumptions or unnecessary tooling.
- **Consequences and trade-offs:** Agents must read and update the docs, and concurrent branches can still conflict. Git status, explicit conflict handling, and merge review remain necessary; the handoff is not live synchronization.

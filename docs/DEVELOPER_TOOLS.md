# Developer Workflow Tools — Graphify & Ponytail

This document describes the project-local installation and daily workflow for **Graphify** and **Ponytail** in the **Bet Net** Real Estate Marketplace project.

---

## 1. Installed Setup Summary

| Tool | Source | Scope & Location | License |
| :--- | :--- | :--- | :--- |
| **Graphify (`graphifyy` v0.9.130)** | `https://github.com/Graphify-Labs/graphify` | Project-local Python `3.14.0` `.venv` at `.venv\` + `.agents\skills\graphify\`, `.agents\rules\graphify.md`, `.agents\workflows\graphify.md` | Apache-2.0 |
| **Ponytail** | `https://github.com/DietrichGebert/ponytail` | Workspace-scoped `.agents\skills\ponytail*\` (7 official skills) + `.agents\rules\ponytail.md` + [AGENTS.md](../AGENTS.md) | MIT |

Both tools are configured **strictly inside this workspace**—no global Python packages, no global Antigravity plugins, and no lifecycle shell hooks were installed outside the project. `.venv/` and `graphify-out/` are excluded from Git in [.gitignore](../.gitignore).

---

## 2. Using Graphify (Knowledge Graph & Architecture Analysis)

### Graph Output Location
All generated artifacts live in `graphify-out/` (gitignored):
- `graphify-out/graph.json` — Queryable GraphRAG knowledge graph (both AST code nodes/edges and semantic spec/design nodes/edges)
- `graphify-out/GRAPH_REPORT.md` — Summary of communities, god nodes (hubs), and cross-file connections
- `graphify-out/graph.html` — Interactive browser visualization
- `graphify-out/manifest.json` — File manifest used for incremental updates

> **Important Distinction:** Because the main Spring Boot and JavaFX application modules are not yet implemented, nodes extracted from `ARCHITECTURE.md`, `DATABASE_DESIGN.md`, `API_DESIGN.md`, `SECURITY.md`, `PROJECT_REQUIREMENTS.md`, and `design/` represent **planned specifications (`_origin: semantic`)**, whereas nodes from `javafx-hello-verify/` and `scripts/design-scan.mjs` represent **actual implemented source code (`_origin: ast`)**.

### Querying Before Editing (PowerShell)
Run queries from the repository root (`c:\Users\user\java_project`) using the project-local `.venv`:

```powershell
# Broad architecture or feature span question
.\.venv\Scripts\graphify query "How does property publication eligibility work?"

# Shortest relationship path between two concepts/symbols
.\.venv\Scripts\graphify path "Property Publication Eligibility" "subscriptions"

# Explain a single node and its neighbors
.\.venv\Scripts\graphify explain "PrimaryController"

# Precise AST lookups (as Java/JS code grows)
.\.venv\Scripts\graphify def App
.\.venv\Scripts\graphify callers PrimaryController
.\.venv\Scripts\graphify outline javafx-hello-verify/src/main/java/com/example/javafxverify/App.java
```

### Keeping the Graph Updated
After adding, editing, or refactoring Java, JS, HTML, or CSS code files:

```powershell
# Incremental AST-only rebuild (fast, deterministic, zero LLM/API cost)
.\.venv\Scripts\graphify update .
```

If you delete files intentionally and the shrink guard blocks the update, pass `--force`:

```powershell
.\.venv\Scripts\graphify update . --force
```

---

## 3. Using Ponytail (Minimal, Maintainable Engineering)

### Antigravity Integration (Workspace-Scoped)
Because the standalone `agy` CLI is not installed on this machine, Ponytail is integrated via Antigravity's native workspace discovery paths:
- **Always-on rule:** [.agents/rules/ponytail.md](../.agents/rules/ponytail.md) (and referenced in [AGENTS.md](../AGENTS.md))
- **On-demand skills:** [.agents/skills/](../.agents/skills/)

| Skill / Command | Purpose |
| :--- | :--- |
| `/ponytail` (`lite` \| `full` \| `ultra` \| `off`) | Minimal complete change discipline: reuse existing codebase helpers/components, skip unrequested complexity, name skipped items & risks |
| `/ponytail-review` | Senior code review of uncommitted changes, branch, or PR (bugs, security, load, missing tests, speed, dead code) |
| `/ponytail-audit` | Full-repository ranked audit for bugs, security holes, scaling risks, missing tests, and bloat |
| `/ponytail-debt` | Collects `shortcut: <limit>, <upgrade trigger>` comments into a debt ledger |
| `/ponytail-gain` | Displays Ponytail's reference benchmark summary |
| `/ponytail-help` | Quick command and mode reference |
| `/ponytail-task-to-pr` | End-to-end task-to-PR workflow *(use only when explicitly invoked by the user, and follow [TEAM_COLLABORATION_AND_GITHUB_WORKFLOW.md](../TEAM_COLLABORATION_AND_GITHUB_WORKFLOW.md))* |

### Project Precedence Guardrail
Ponytail's brevity **never** overrides:
- [AGENTS.md](../AGENTS.md) (Git rules, Bet Net brand identity, stack constraints)
- [ARCHITECTURE.md](../ARCHITECTURE.md) (4-layer architecture, Spring Boot + JDBC + JavaFX REST boundaries)
- [SECURITY.md](../SECURITY.md) (authentication, RBAC, upload validation, parameterized SQL, webhook idempotency)
- [design/DESIGN.md](../design/DESIGN.md) & [docs/UI_UX_GUIDELINES.md](./UI_UX_GUIDELINES.md) (approved Navy/Gold/Blue/Ivory tokens, accessibility, UI UX Pro Max workflow)

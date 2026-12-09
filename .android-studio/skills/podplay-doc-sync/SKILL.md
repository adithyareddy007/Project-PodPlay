---
name: podplay-doc-sync
description: Automatically updates PodPlay documentation files (docs/architecture/, docs/roadmap/, docs/tracking/) whenever project code, bug fixes, architecture decisions, or sprint tasks are modified.
---

# PodPlay Documentation Sync Skill

This skill enforces automatic documentation synchronization whenever code changes are executed in the PodPlay codebase.

## Execution Protocol

### 1. After Bug Fixes or Code Corrections
Whenever a bug or issue listed in `docs/roadmap/backlog.md` is fixed:
- Open [`docs/roadmap/backlog.md`](file:///C:/Repos/Project-PodPlay/docs/roadmap/backlog.md).
- Mark the target bug as completed (`[x]`).
- Open [`docs/tracking/current-sprint.md`](file:///C:/Repos/Project-PodPlay/docs/tracking/current-sprint.md) and update the task checklist item to `[x]`.

### 2. After Architectural or Package Refactoring
Whenever modifying core modules in `ui/`, `player/`, or `data/`:
- Check the **Component Change Matrix** in [`docs/architecture/overview.md`](file:///C:/Repos/Project-PodPlay/docs/architecture/overview.md).
- If a new component or data flow is introduced, update the Mermaid diagram or table in `overview.md`.
- If a major structural decision is made, create a new ADR entry in [`docs/architecture/decisions.md`](file:///C:/Repos/Project-PodPlay/docs/architecture/decisions.md) using [`docs/architecture/adr-template.md`](file:///C:/Repos/Project-PodPlay/docs/architecture/adr-template.md).

### 3. After New Features or Roadmap Progress
- Update [`docs/roadmap/milestones.md`](file:///C:/Repos/Project-PodPlay/docs/roadmap/milestones.md) when completing a milestone or adding a new epic.

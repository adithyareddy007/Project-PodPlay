# PodPlay Documentation Sync Skill Reference

> **Domain**: Agent Skills & Operations  
> **Skill Location**: `.android-studio/skills/podplay-doc-sync/SKILL.md`

This document defines the custom **`podplay-doc-sync`** skill that ensures AI agents automatically sync documentation whenever code changes are executed in PodPlay.

## Protocol Rules

1. **Bug Fixes**: Mark corresponding items `[x]` in `docs/roadmap/backlog.md` and `docs/tracking/current-sprint.md`.
2. **Architecture Refactoring**: Update `docs/architecture/overview.md` (Change Matrix & diagrams) and add ADR entries to `docs/architecture/decisions.md` if necessary.
3. **Sprint Progression**: Keep `docs/tracking/current-sprint.md` updated as tasks progress.

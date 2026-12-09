# AI Agent Workflow Guide

> **Domain**: Developer & Agent Operations  
> **Parent Hub**: [docs/README.md](../README.md)

This document provides explicit guidelines for AI agents when reading, making edits, or modifying PodPlay source code and documentation.

## 1. Simple Bug Fixes (e.g., Data parsing, null checks)
1. Open [`roadmap/backlog.md`](../roadmap/backlog.md) and identify the target issue and source file link.
2. Read the target source file using `read_file`.
3. Apply the contiguous fix using `replace_file_content`.
4. Update [`roadmap/backlog.md`](../roadmap/backlog.md) to mark the item `[x]`.
5. Update [`tracking/current-sprint.md`](../tracking/current-sprint.md) if the task is part of the active sprint.

## 2. Major Code Refactoring (e.g., Playback engine, Navigation, Data sources)
1. Review the **Component Change Matrix** in [`architecture/overview.md`](../architecture/overview.md) to evaluate blast radius.
2. Check if an Architecture Decision Record is required in [`architecture/decisions.md`](../architecture/decisions.md).
3. Execute source changes across affected files using `replace_file_content` or `multi_replace_file_content`.
4. Update `architecture/overview.md` or `architecture/decisions.md` to reflect new design rules.
5. Verify changes with `./gradlew.bat :app:assembleDebug`.

## 3. Editing Documentation Files
- Always maintain the top navigation block (`> **Domain**: ... | **Parent Hub**: ...`).
- Use markdown links targeting exact source files (e.g., `[`FileName.kt`](../../app/src/main/java/...)`).

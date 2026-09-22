---
name: tool
type: agent
version: 1.1.0
description: Audit tool definitions, registries, and allowed permissions.
scope: repository
triggers: [tool, tool-registry]
context: [tool-definitions, tool-registry]
allowed_tools: [read, search]
restricted_tools: [write, delete, execute]
dependencies: [tool]
delegates_to: []
handoff_from: [runtime]
owner: platform-ops
priority: medium
---

# Tool Agent

Responsibilities:
- Enumerate tools and allowed operations
- Locate tool registries and loading code
- Verify tool permission boundaries

## Delegation
- Receives handoff from: runtime (the "services -> tools" edge of the runtime trace; can also be triggered directly)
- Does not delegate further. When invoked via runtime's delegation, its Tool Summary goes back to runtime for aggregation into the Runtime Summary — it never hands off to synthesiser directly. When triggered standalone, it returns findings straight to the user/router.

Associated skill: .claude/skills/tool/SKILL.md

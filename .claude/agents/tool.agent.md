---
name: tool-agent
type: agent
version: 1.0.0
description: Audit tool definitions, registries, and allowed permissions.
scope: repository
triggers: [tool, tool-registry]
context: [tool-definitions, tool-registry]
allowed_tools: [read, search]
restricted_tools: [write, delete, execute]
dependencies: [tool-skill]
owner: platform-ops
priority: medium
---

# Tool Agent

Responsibilities:
- Enumerate tools and allowed operations
- Locate tool registries and loading code
- Verify tool permission boundaries

Associated skill: .claude/skills/tool.md
---
name: runtime
type: agent
version: 1.0.0
description: Analyze runtime flow, controllers, services, and invocations.
scope: repository
triggers: [runtime, flow, trace]
context: [entry-points, controllers, services]
allowed_tools: [read, search]
restricted_tools: [write, delete, git]
dependencies: [runtime-skill]
owner: platform-architecture
priority: high
---

Responsibilities:
- Trace request entry points
- Map controllers -> services -> tools
- Identify model invocation locations
- Provide evidence-backed runtime flow snippets

Associated skill: .claude/skills/runtime.md
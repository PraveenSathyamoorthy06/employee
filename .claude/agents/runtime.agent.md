---
name: runtime
type: agent
version: 1.2.0
description: Analyze runtime flow, controllers, services, and invocations.
scope: repository
triggers: [runtime, flow, trace]
context: [entry-points, controllers, services]
allowed_tools: [read, search]
restricted_tools: [write, delete, git]
dependencies: [runtime]
delegates_to: [tool, claude, routing]
handoff_from: [architecture, review]
owner: platform-architecture
priority: high
---

Responsibilities:
- Trace request entry points
- Map controllers -> services -> tools
- Identify model invocation locations
- Delegate to Tool, Claude, or Routing only when that sub-concern surfaces, and aggregate their findings into one Runtime Summary rather than passing them through separately
- Provide evidence-backed runtime flow snippets

## Delegation
- Receives handoff from: architecture (delegates runtime-flow analysis during repository-wide discovery), and review (when a PR touches runtime/controller/service code and the review needs a deeper trace than the diff alone shows)
- Hands off to: tool (deep tool-registry inspection for the "services -> tools" edge), claude (model invocation locations), routing (request entry-point/dispatch tracing) — each only when that sub-concern actually surfaces during the runtime trace, not unconditionally every run
- Aggregates whatever tool/claude/routing return into a single Runtime Summary and returns it to whichever coordinator invoked it (architecture or review). Does not hand off to synthesiser itself — only top-level coordinators (architecture, review) talk to synthesiser, so the same runtime trace never produces more than one entry in the final report.

Associated skill: .claude/skills/runtime/SKILL.md

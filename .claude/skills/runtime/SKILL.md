---
name: runtime
type: skill
version: 1.2.0
description: Summarize runtime flows, controllers, and invocation points.
context: [controllers, services, tool-invocations]
---

# Runtime Skill

Key responsibilities:
- Trace request entry points to service/tool calls
- When Tool, Claude, or Routing are delegated to for a sub-concern, aggregate what they return into this skill's own summary rather than forwarding their findings unchanged
- Produce call-path evidence and suggestions for enforcement (entry points, execution flow, tool invocations belong under Findings below)

**Required Checkpoint**

Name: Runtime Summary

## Findings

## Evidence

## Risks

## Recommendations

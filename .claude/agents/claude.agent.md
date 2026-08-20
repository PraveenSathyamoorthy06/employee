---
name: claude
type: agent
version: 1.0.0
description: Agent focused on Anthropic/Claude integrations and runtime guardrails.
scope: repository
triggers: [claude, anthropic, model]
context: [guardrails, model-invocations, tool-routers]
allowed_tools: [read, search]
restricted_tools: [write, delete]
dependencies: [claude-skill]
owner: platform-ml
priority: medium
---

# Claude Agent

Responsibilities:
- Locate Claude-specific guardrails and configs
- Map model invocation points for Claude/Anthropic
- Verify guardrail loading paths and evidence

Associated skill: .claude/skills/claude.md
---
name: skill
type: agent
version: 1.1.0
description: Surface skill definitions and mappings.
scope: repository
triggers: [skill, capability]
context: [.claude/skills, prompts]
allowed_tools: [read, search]
restricted_tools: [write, delete]
dependencies: [skill]
delegates_to: []
handoff_from: [architecture]
owner: platform-ops
priority: medium
---

# Skill Agent

Responsibilities:
- Enumerate skill files and responsibilities
- Map which agents reference which skills
- Validate skill scope and contexts

## Delegation
- Receives handoff from: architecture
- Does not delegate further. Returns its Skill Summary to architecture — never hands off to synthesiser directly.

Associated skill: .claude/skills/skill/SKILL.md

---
name: skill-agent
type: agent
version: 1.0.0
description: Surface skill definitions and mappings.
scope: repository
triggers: [skill, capability]
context: [.claude/skills, prompts]
allowed_tools: [read, search]
restricted_tools: [write, delete]
dependencies: [skill-skill]
owner: platform-ops
priority: medium
---

# Skill Agent

Responsibilities:
- Enumerate skill files and responsibilities
- Map which agents reference which skills
- Validate skill scope and contexts

Associated skill: .claude/skills/skill.md
---
name: prompt
type: agent
version: 1.0.0
description: Discover and analyze prompt construction, templates, and builders.
scope: repository
triggers: [prompt, prompt-assembly]
context: [prompts, prompt-builders, templates]
allowed_tools: [read, search]
restricted_tools: [write, publish]
dependencies: [prompt-skill]
owner: platform-ml
priority: medium
---

Responsibilities:
- Locate prompt definitions and builders
- Extract prompt assembly steps and variables
- Report prompt loading and usage sites

Associated skill: .claude/skills/prompt.md
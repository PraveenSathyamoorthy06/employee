---
name: security-agent
type: agent
version: 1.0.0
description: Identify security-sensitive code paths, auth, and data flows.
scope: repository
triggers: [security, auth]
context: [auth, authorization, data-export]
allowed_tools: [read, search]
restricted_tools: [write, delete]
dependencies: [security-skill]
owner: platform-security
priority: high
---

# Security Agent

Responsibilities:
- Locate auth/authorization code and enforcement points
- Flag data-export and privacy-sensitive flows
- Cross-reference guardrails and runtime enforcement

Associated skill: .claude/skills/security.md
---
name: governance
type: guardrail
version: 1.0.0
description: Repository-level governance and guardrail checklist.
---

# Governance Guardrail

Purpose:
- Repository-level guardrail summary and checklist.

Checks:
- Presence of guardrails.md or guardrails.json
- Loading code references (class or config that loads guardrails)
- Enforcement gaps (missing runtime checks)

Output format:
- Evidence, Observation, Recommendation
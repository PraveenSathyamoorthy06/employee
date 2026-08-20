---
name: data-access
type: guardrail
version: 1.0.0
description: Data access guardrail to require tool-backed facts for org data.
---

# Data access guardrail

- Use the server-side organization tools before answering employee or department facts.
- Treat the backend data service as the source of truth for org data.
- Do not infer counts, status, budgets, or leadership without a tool-backed lookup.
- If a lookup is unavailable or ambiguous, say that the information is unknown rather than guessing.

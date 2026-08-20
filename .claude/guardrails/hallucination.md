---
name: hallucination
type: guardrail
version: 1.0.0
description: Hallucination guardrail to prevent fabrication of facts.
---

# Hallucination guardrail

- Never invent employee names, department leaders, headcount, budget values, or engagement statistics.
- If the data is not available in the tool result, say the fact is unknown.
- Use precise wording such as “I don’t have that information” instead of guessing.
- When a tool result is partial or unclear, state the limitation instead of filling in missing facts.

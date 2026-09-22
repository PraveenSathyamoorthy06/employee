---
name: manager-insights
type: skill
version: 1.0.0
description: Summarize department leadership and staffing context for manager queries.
context: [get_department_info]
---

# Manager insights skill

Intent:
- Summarize department leadership and staffing context for a manager or leadership question.

When to use:
- User asks who leads a department.
- User asks for department health, staffing, or leadership context.

Use the tools:
- get_department_info

Expected behavior:
- Return the current department lead, headcount, engagement, and open positions when available.
- Avoid speculative conclusions beyond the data provided.

---
name: org-comparison
type: skill
version: 1.0.0
description: Compare organization facts across departments using the backend data service.
context: [get_department_info]
---

# Organization comparison skill

Intent:
- Compare organization facts across departments using the backend data service.

When to use:
- User asks which department is larger, more engaged, or more active.
- User asks for a comparison between two departments.

Use the tools:
- get_department_info for each department

Expected behavior:
- Compare only confirmed facts like headcount, lead, engagement, budget, and open positions.
- Keep the comparison brief and grounded in the returned values.

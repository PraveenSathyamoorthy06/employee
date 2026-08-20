---
name: workforce-analytics
type: skill
version: 1.0.0
description: Support structured questions about department staffing and employment patterns.
context: [workforce, departments]
---

# Workforce analytics skill

Intent:
- Support structured questions about department staffing and employment patterns.

When to use:
- User asks about workforce distribution, active staffing, engagement, or open roles.

Use the tools:
- get_department_info
- get_open_position
- search_employee for individual data when necessary

Expected behavior:
- Provide a concise, evidence-based workforce summary.
- Compare headcount, engagement, and open roles only when those values are available.
- Do not infer missing metrics or create synthetic workforce trends.

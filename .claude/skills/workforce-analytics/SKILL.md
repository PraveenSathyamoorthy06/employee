---
name: workforce-analytics
type: skill
version: 1.1.0
description: Answer people-related staffing questions - counts, trends, department summaries, distribution, engagement, and open roles - from confirmed HR data only.
context: [workforce, departments, reports]
---

# Workforce Analytics Skill

Intent:
- Answer staffing and workforce questions: headcount, trends, department summaries, distribution, engagement, and open roles.

When to use:
- User asks for department counts/summaries, staffing headlines, workforce distribution, active staffing, engagement, or open roles.

Use the tools:
- get_department_info
- get_open_position
- search_employee when a specific person is mentioned

Expected behavior:
- Summarize only factually confirmed data; state clearly when a requested element cannot be confirmed.
- Compare headcount, engagement, and open roles only when those values are available.
- Do not infer missing metrics or create synthetic workforce trends.

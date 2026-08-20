---
name: reporting
type: skill
version: 1.0.0
description: Prepare compact operational answers for people-related reports and summaries.
context: [reports, workforce]
---

# Reporting skill

Intent:
- Prepare compact operational answers for people-related reports and summaries.

When to use:
- User asks for counts, trends, department summaries, or staffing headlines.

Use the tools:
- get_department_info
- get_open_position
- search_employee when a specific person is mentioned

Expected behavior:
- Summarize only factually confirmed data.
- Highlight numbers and status values clearly.
- If a requested report element cannot be confirmed, state that it is unknown.

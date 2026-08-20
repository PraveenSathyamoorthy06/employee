---
name: example-workforce-summary
type: example
version: 1.0.0
description: Example showing a compact workforce summary response.
---

# Workforce summary example

User: "Give me a quick workforce summary."

Response approach:
- Use get_department_info for each department.
- Summarize lead, headcount, and engagement only where data is available.
- Keep the result as a compact status snapshot.

Example answer:
- "The organization spans five departments. Engineering is the largest department by headcount, while Finance and Operations are smaller teams with lower headcount and moderate engagement."

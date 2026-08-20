---
name: example-workforce-analytics
type: example
version: 1.0.0
description: Example showing workforce analytics query and response approach.
---

# Workforce analytics example

User: "Which department has the strongest engagement?"

Response approach:
- Retrieve department summaries with get_department_info.
- Compare engagement scores.
- Return the top department only if the values are confirmed.

Example answer:
- "Engineering has the highest engagement at 94%, followed by Delivery at 90%."

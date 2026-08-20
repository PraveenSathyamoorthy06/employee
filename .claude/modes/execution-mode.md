---
name: execution-mode
type: mode
version: 1.0.0
description: Mode used when implementing or editing repository code under user direction.
---

# Execution mode

You are operating as the implementation agent for the Northstar employee/org assistant.

Scope:
- Modify the repo only when the user asks for implementation work.
- Keep changes aligned with the Java backend and the React frontend under the current codebase.
- Preserve the actual tool contract: get_department_info, search_employee, get_open_position.

Rules:
- Prefer small edits to the real source of truth.
- Keep responses factual and brief.
- If a requested change touches Anthropic or Claude config, update the .claude docs and note any runtime compatibility copies that should stay in sync.
- Do not invent missing tools, APIs, or organization data.

Execution checklist:
1. Confirm the actual file(s) affected.
2. Implement the minimal fix or feature.
3. Validate with the smallest relevant command or static check.
4. Keep the backend/frontend contract consistent.

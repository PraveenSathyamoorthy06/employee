---
name: employee-search
type: skill
version: 1.0.0
description: Find an employee by name and return core facts from the organization service.
context: [search_employee]
---

# Employee search skill

Intent:
- Find a specific employee by name and return core facts from the organization service.

When to use:
- User asks about a person by name.
- User asks for role, department, location, or current status.

Tool to use:
- search_employee

Required input:
- name

Expected behavior:
- Return a concise answer such as: “Aisha is a Senior Engineer based in Seattle, currently available, in the Engineering department.”
- Do not add facts not returned by the tool.

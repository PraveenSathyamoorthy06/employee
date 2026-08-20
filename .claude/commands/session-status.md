---
description: Display usage metrics, memory, and active context for a session
argument-hint: [session-id|session-name]
---

# Session Status

Provide session metrics and context information.

## Inputs

Argument is optional.

Examples:

/session-status
/session-status 8f4c2a9d
/session-status employee-bot-analysis

## Behavior

When no argument is provided:

- Use the current active session.
- Report metrics for the active conversation.

When a session identifier is provided:

- Attempt to locate the specified session.
- If found, return metrics for that session.
- If unavailable, clearly state that the session could not be located.

## Validation

Never fabricate:

- Token counts
- Memory consumption
- Cost estimates
- Session identifiers

If telemetry is unavailable:

"Metrics are not exposed by the current runtime."

## Output Format

# Session Overview

Session:
<session-id-or-name>

Status:
Active | Archived | Not Found | Unknown

Created:
<value if available>

Last Activity:
<value if available>

---

# Usage Metrics

Token Usage

Input Tokens:
<value | unavailable>

Output Tokens:
<value | unavailable>

Total Tokens:
<value | unavailable>

Estimated Cost:
<value | unavailable>

---

# Memory & Context

Working Memory:
<summary>

Stored Memory:
<summary>

Active Context Size:
<value if available>

---

# Loaded Components

Mode:
<Plan | Execute | Review>

Skills:
- skill-1
- skill-2

Guardrails:
- privacy
- tool-first
- response-format

Tools:
- employee-search
- org-analytics

---

# Current Focus

Objective:
<summary>

Recent Activities:
- item
- item
- item

---

# Recommendations

- Suggested next actions

---

# Confidence

Exact
Estimated
Unavailable
---
name: architecture-review
type: skill
version: 1.1.0
description: Architecture review skill for the `review` agent; focuses on gap analysis, compliance validation, and recommendations.
preferred_agent: review
context: [architecture, review, gaps, compliance]
---

# Architecture Review Skill (for Review Agent)

Purpose
- Perform targeted architecture-level reviews driven by the `review` agent. Focus on gap analysis, compliance checks, missing implementations, and pragmatic recommendations.

Responsibilities (Review mode)
- Gap analysis: identify deviations from the architecture checklist and provide evidence-backed findings.
- Compliance validation: check for adherence to guardrails, patterns, and policy documents.
- Missing implementation: detect partially implemented or absent architecture-required pieces.
- Recommendations: provide actionable, prioritized remediation steps.

Workflow (aggregates subagent outputs)
1. Receive checklist and candidate files (from discover mode or direct input).
2. Fork subagents to inspect narrow file sets and return evidence + confidence.
3. Aggregate findings into the structured JSON schema used by the common agent.
4. Prioritize findings and surface top Mandatory Gaps and quick wins.

Output schema (per finding)
```
{
  "id": "<integer, sequential, starts from 1>",
  "requirement": "string",
  "status": "NOT_IMPLEMENTED|PARTIAL|IMPLEMENTED|NA",
  "confidence": 0-100,
  "evidence": ["path/to/file:line"],
  "finding": "short human summary",
  "recommendation": "short actionable recommendation",
  "classification": "Mandatory Gap|Recommended Gap|Future Enhancement|Not Applicable"
}
```

Reporting
- Return a JSON array of findings plus a short human narrative highlighting the top 5 mandatory gaps and recommended next steps.

Grounding and constraints
- Every non-NA finding must include at least one evidence item (file:path or file:path:line).
- Include `confidence` and classify the gap per the allowed classification set.
- Avoid making implementation claims without code or doc evidence; instead mark as `Needs Verification` with recommended checks.

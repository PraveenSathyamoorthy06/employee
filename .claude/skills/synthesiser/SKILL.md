---
name: synthesiser
type: skill
version: 1.3.0
description: Merge and de-duplicate coordinator-level findings (from architecture, review, or future top-level coordinators) into a single, prioritized synthesis report. Does not discover files or perform domain analysis itself.
preferred_agent: synthesiser
context: [consolidation, synthesis, reporting]
---

# Synthesiser Skill

Purpose
- Merge findings already consolidated by a top-level coordinator agent into one coherent, evidence-traceable report. Generic by design: any agent that lists `synthesiser` in its `delegates_to` frontmatter is a valid input source — today that's `architecture` and `review` — and this skill does not need to change when a new coordinator is added.

Inputs
- Coordinator-level finding sets only, in the common finding schema (`id`, `requirement`, `status`, `confidence`, `evidence`, `finding`, `recommendation`, `classification`). A coordinator (architecture, review) has already merged its own specialists' checkpoints (Runtime/Config/Governance/Prompt/Skill/Security Summary, each in the fixed shape `Name: <Domain> Summary` / Findings / Evidence / Risks / Recommendations) before handing off — this skill never receives a raw specialist checkpoint directly.

Workflow
1. Collect: gather every coordinator output handed off via `handoff_from` (see synthesiser's frontmatter for the current producer list — coordinators only, not specialists).
2. Normalize: map every input into the common finding schema regardless of source format.
3. De-duplicate & cross-reference: merge findings that point at the same file/module across coordinators, keeping the strongest evidence and noting all contributing coordinators (and, transitively, specialists).
4. Prioritize: rank by classification (Mandatory Gap > Recommended Gap > Future Enhancement > Not Applicable), then by confidence.
5. Synthesize: produce one consolidated report. Never invent a finding that isn't backed by at least one upstream evidence block, and never re-derive a finding a coordinator already produced.

Output format
- Executive summary (3-6 lines).
- Consolidated findings table: requirement, status, confidence, evidence, source coordinator(s), classification.
- Top Mandatory Gaps and quick wins, called out separately.
- Open items marked "Needs Verification" where upstream evidence was insufficient or conflicting.

Grounding rules
- Every consolidated finding must retain at least one original evidence reference (file path, optionally line) from its source.
- Do not resolve conflicting findings from different coordinators by guessing; surface the conflict explicitly and cite both sources.
- Attribute each finding to its originating coordinator so the report remains traceable back to the analysis that produced it.

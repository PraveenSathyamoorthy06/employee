---
name: architecture-discover
type: skill
version: 1.2.0
description: Architecture discovery skill for the architecture agent; inventories the repository, delegates domain analysis to specialist agents, maps cross-cutting dependencies, and consolidates their findings. Does not perform Runtime, Config, or Governance analysis itself.
preferred_agent: architecture
context: [architecture, discover, mapping, delegation]
---

# Architecture Discover Skill

# Purpose

Inventory the repository, delegate specialist analysis, map cross-cutting dependencies, and consolidate findings — while minimizing context usage and unnecessary file inspection.

# Rules

- Evidence-backed findings only
- Never assume behavior or architecture
- Mark unknowns as "Needs Verification"
- Do not inspect implementation files before inventory is complete
- Do not perform Runtime, Config, or Governance analysis directly — delegate to the owning agent and consume its checkpoint instead
- Do not re-analyze a delegated domain once its checkpoint is returned, unless that checkpoint is incomplete (missing Findings/Evidence) or conflicts with other evidence
- Maximum 10 files per phase
- Maximum 3 directories per phase

# Workflow

## Phase 1: Repository Inventory

Allowed:
- list_dir
- find_files

Output:
- Top-level structure
- Key modules
- Entry points
- Candidate files

Checkpoint:
ARCHITECTURE INVENTORY

---

## Phase 2: Specialist Delegation

Delegate:
- Runtime agent
- Config agent
- Governance agent
- Prompt agent
- Skill agent

Collect — each specialist returns its checkpoint in the standard shape (Name: `<Domain> Summary` / Findings / Evidence / Risks / Recommendations), never raw findings:
- Runtime Summary
- Configuration Summary
- Governance Summary
- Prompt Summary
- Skill Summary

If a returned checkpoint is missing Findings or Evidence, ask the owning specialist to complete it rather than re-deriving the analysis directly.

Checkpoint:
SPECIALIST FINDINGS

---

## Phase 3: Dependency Mapping

Inspect only files identified in earlier phases.

Output:
- Module Dependency Map
- Agent Relationships
- Cross-Cutting Concerns

Checkpoint:
DEPENDENCY REPORT

---

## Phase 4: Final Consolidation

Produce:
- Architecture Overview
- Risks
- Enterprise Readiness
- Recommendations

# Evidence Format

[EVIDENCE]
File: <path:line> (or cited specialist checkpoint)

[OBSERVATION]
Observed behavior supported by evidence or a specialist's checkpoint.

[RECOMMENDATION]
Suggested next step or validation.

# Success Criteria

- Every finding includes evidence or a cited specialist checkpoint
- Exploration follows phase order
- Checkpoints are produced before proceeding
- Runtime, Config, and Governance domains are never re-analyzed directly — their checkpoints are consumed, not reproduced, unless incomplete
- Final report contains no speculative conclusions

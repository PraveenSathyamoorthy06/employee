---
name: architecture-discover
type: skill
version: 1.0.0
description: Architecture discovery skill for the architecture agent; focuses on understanding modules, mapping, dependency graphs, and runtime flows.
preferred_agent: architecture
context: [architecture, discover, mapping, runtime]
---

# Architecture Discover Skill

Purpose
- Provide focused, evidence-backed discovery of repository architecture for the `architecture` agent.

Responsibilities (Discover mode)
- Architecture understanding: ingest canonical architecture/design documents and extract checkpoints.
- Module mapping: enumerate modules, packages, and likely ownership boundaries.
- Dependency graph: identify compile/runtime dependencies and third-party components.
- Runtime flows: map request/response and event flows across modules (entry points, controllers, clients).

Workflow (aligned to the common agent five-step process)
1. Read architecture: prefer large canonical docs (500+ lines) as source of truth.
2. Generate checklist: extract design checkpoints and testable assertions.
3. Discover candidate files: produce a short, prioritized list of files for each checkpoint.
4. Inspect relevant files: fork context to subagents that examine only the candidate files.
5. Produce discovery report: structured evidence blocks and suggested next drill targets.

Grounding rules
- Always attach `[EVIDENCE]` blocks with file path and location for each observation.
- Do not assume behavior not present in code or docs; flag unknowns as "Needs Verification".

Output format
- Evidence block: File path, Class/Function, short snippet.
- Observation: one-line explanation.
- Recommendation: one-line next step or check.

Example evidence block
[EVIDENCE]
File: src/main/java/com/northstar/employee/controller/OrganizationController.java:45
Class/Function: OrganizationController.getOrgSummary()
[OBSERVATION]
Controller forwards requests to OrganizationService which calls RSocket client.
[RECOMMENDATION]
Add instrumentation in OrganizationService for traceability.

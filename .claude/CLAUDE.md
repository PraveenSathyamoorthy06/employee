---
name: claude-config
type: doc
version: 1.0.0
description: Repository-level Claude/Anthropic configuration and canonical layout.
---

# CLAUDE Agent Configuration

This repository�s canonical Claude configuration now lives under the repo-local .claude tree.
The backend Anthropic files under agents/src/main/resources/anthropic remain as compatibility copies
for the Spring Boot runtime, but the editable source of truth for planning and behavior is here.

## Purpose
- Define the behavior of the Northstar HR assistant for employee and department questions.
- Keep planning, execution, guardrails, skills, prompts, and examples in a single repo-local layout.
- Keep the frontend and backend contracts aligned with the actual tool set in the Java service layer.

## Canonical structure

```text
.claude/
├── CLAUDE.md
├── AGENTS.md
├── .review.agent.md
├── lint-rules.eslintrc.json
├── commands/
│   └── session-status.txt
├── modes/
│   ├── plan-mode.md
│   ├── execution-mode.md
│   └── review-mode.md
├── guardrails/
│   ├── privacy.md
│   ├── data-access.md
│   ├── response-format.md
│   └── hallucination.md
├── skills/
│   ├── employee-search.md
│   ├── org-comparison.md
│   ├── manager-insights.md
│   ├── reporting.md
│   ├── workforce-analytics.md
│   └── review.md
├── prompts/
│   ├── planner.txt
│   ├── tool-selection.txt
│   ├── responder.txt
│   └── session-status.txt
└── examples/
    ├── comparison.md
    ├── analytics.md
    └── workforce.md
```

## Runtime config

```yaml
agent: claude
description: "Northstar HR assistant for employee and org question answering"
allowed_models:
  - claude-opus-5
  - claude-sonnet-5
  - claude-fable-5
token_budget: 16000
source_of_truth:
  root: ".claude/"
  modes: ".claude/modes/"
  guardrails: ".claude/guardrails/"
  skills: ".claude/skills/"
  prompts: ".claude/prompts/"
  examples: ".claude/examples/"
  lint_rules: ".claude/lint-rules.eslintrc.json"
backend:
  root: "agents/"
  runtime_guardrails: "agents/src/main/resources/anthropic/guardrails.json"
  runtime_plan_mode: "agents/src/main/resources/anthropic/plan-mode.md"
frontend:
  app_root: "bot/"
  client_config: "bot/src/claude/config.js"
  api_guardrails: "/api/anthropic/guardrails"
  api_tool_metadata: "/api/anthropic/tool-metadata"
workspace:
  repo_root: "."
  agent_registry: "AGENTS.md"
  review_agent: ".review.agent.md"
mode_defaults:
  plan_mode_enabled_by_default: false
  admin_editable: false
```

## Behavior contract
- Use the repo-local .claude content as the authoritative planning and communication policy.
- The backend tools currently in scope are: get_department_info, search_employee, and get_open_position.
- Keep responses brief, factual, and grounded in the organization data service.
- Do not invent headcount, leader names, budget values, or department summaries.
- Prefer tool use over guesswork when the user asks for employee or department facts.

## Repo-specific guardrails
- Privacy: do not expose secrets, tokens, or internal-only metadata.
- Data access: use server-side tools before answering organization facts.
- Response format: keep answers short, clear, and actionable.
- Hallucination control: if uncertain, say what is unknown instead of guessing.

## Linting
- Path-specific lint rules are in .claude/lint-rules.eslintrc.json.
- They apply to frontend JS under bot/src/**/*.js and bot/src/**/*.jsx.

## Registry activation status
- `ModeRegistry` and `SkillRegistry` in the Java backend were activated in Phase 2 WP1: both are
  wired `@Component`s loading `.claude/modes/*.md` and `.claude/skills/<name>/SKILL.md` respectively
  (the latter filtered by `claude.skills.domain-allowlist`). A new `AgentRegistry` loads
  `.claude/agents/*.agent.md`. None of the three are wired into routing/orchestration yet — that is
  Phase 2 WP4/WP6 scope.
- `ResearchContext` remains quarantined (deprecated, not deleted, not wired).
- See docs/adr/0001-mode-skill-registry-activation.md for rationale and history.

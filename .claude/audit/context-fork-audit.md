% Context Fork Audit — .claude configs

This file lists all inspected `.claude` MD files from the attached folders and classifies: (1) whether the file contains context-fork / subagent guidance, and (2) whether, in an ideal setup, that file should allow a context fork (i.e., run as a subagent that does not pollute main conversation memory).

Format: three columns — `File`, `Contains Context-Fork/Subagent` (Yes/No with evidence), `Needs Fork?` (Yes/No + rationale).

| File | Contains Context-Fork / Subagent | Needs Fork? (Yes/No + Rationale / Evidence) |
|---|---:|---|
| .claude/agents/architecture.agent.md | Yes — contains `context: [fork, ...]` and discovery strategy encouraging targeted reads. | Yes — architecture discovery performs progressive, narrow exploration; forking prevents main convo overload. Evidence: agent defines progressive exploration and `context: [fork,...]`. |
| .claude/agents/review.agent.md | Yes — explicit `Subagent Guidance` and mentions skills may spin off subagents. | Yes — review aggregations should run in forked subagents for narrow file scans and evidence returns. Evidence: "Skills may spin off subagents (or sub-requests) that fork the conversation context...". |
| .claude/agents/claude.agent.md | No — agent focuses on Anthropic runtime guardrails and integrations (no fork/subagent text found). | No — not necessary; Anthropic integration guidance should remain in main context. |
| .claude/agents/config.agent.md | No — configuration discovery agent; no fork/subagent language found. | No — config discovery can be shallow reads; fork not required unless heavy scanning is needed. |
| .claude/agents/governance.agent.md | No — governance remit only; no fork/subagent text found. | No — keep in main context; findings are high-level. |
| .claude/agents/prompt.agent.md | No — prompt-focused agent; no fork/subagent language found. | No — prompt analysis is compact; fork not required. |
| .claude/agents/routing.agent.md | No — routing analysis agent; no explicit fork/subagent language found. | Maybe — only if routing tracing requires heavy file traversal; otherwise keep in main context. |
| .claude/agents/runtime.agent.md | No — runtime agent config; no fork/subagent language found. | Maybe — fork if runtime flow mapping becomes large; default: No. |
| .claude/agents/security.agent.md | No — security-focused agent; no fork/subagent language found. | No — security checks are targeted; do not fork unless scanning broad surface. |
| .claude/agents/skill.agent.md | No — skill registry agent; no fork/subagent language. | No — keep in main context. |
| .claude/agents/synthesiser.agent.md | No — summarization agent; no fork/subagent language. | No — summarization stays in main context. |
| .claude/agents/tool.agent.md | No — tool-audit agent; no fork/subagent language. | No — keep in main context; only fork for heavy registry scans. |

| .claude/commands/review.command.md | No — command template; no fork/subagent language found. | No — commands are single-shot. |
| .claude/commands/session-status.md | No — status command; no fork/subagent language. | No |

| .claude/skills/architecture-discover.md | Yes — `preferred_agent: architecture` and workflow includes "fork context to subagents". | Yes — discovery is explicitly progressive and should fork per checkpoint. Evidence: skill workflow step 4. |
| .claude/skills/architecture-review.md | Yes — `preferred_agent: review` and workflow includes "Fork subagents to inspect narrow file sets". | Yes — review aggregates subagent outputs; fork prevents polluting main conversation. |
| .claude/skills/review.md (code-review) | Yes — mentions subagents can be used to explore narrow file sets. | Yes — code-review benefits from narrow subagent file scans when validating diffs. |
| .claude/skills/claude.md | No — claude skill doc; no fork language found. | No |
| .claude/skills/config.md | No — config skill; no fork language. | No |
| .claude/skills/employee-search.md | No — search skill; no fork language. | No |
| .claude/skills/manager-insights.md | No — insights skill; no fork language. | No |
| .claude/skills/org-comparison.md | No — comparison skill; no fork language. | No |
| .claude/skills/prompt.md | No — prompt skill; no fork language. | No |
| .claude/skills/reporting.md | No — reporting skill; no fork language. | No |
| .claude/skills/routing.md | No — routing skill; no fork language. | Maybe — only fork if deep routing traces required. |
| .claude/skills/runtime.md | No — runtime skill; no fork language. | Maybe — fork if runtime flow mapping gets large. |
| .claude/skills/security.md | No — security skill; no fork language. | No — targeted security checks fine in main context. |
| .claude/skills/skill.md | No — skill-management doc; no fork language. | No |
| .claude/skills/tool.md | No — tool skill; no fork language. | No |
| .claude/skills/workforce-analytics.md | No — analytics skill; no fork language. | No |

| .claude/guardrails/data-access.md | No — guardrail; no fork text. | No — guardrails should stay in main context. |
| .claude/guardrails/governance.md | No | No |
| .claude/guardrails/hallucination.md | No | No |
| .claude/guardrails/privacy.md | No | No |
| .claude/guardrails/response-format.md | No | No |

Notes & Recommendations
- Keep explicit context-fork/subagent guidance in a small set of files: agents that coordinate discovery (`architecture.agent.md`) and the `review` agent, plus the corresponding discovery/review skills. This reduces accidental forking.  
- Avoid adding `fork` or `subagent` text to guardrails, prompts, modes, and generic skills.  
- For `Maybe` rows, prefer runtime heuristics: default to no fork; fork only when the task's checklist or candidate-file list exceeds a safe threshold (for example, >50 files or >200KB of aggregated content).  
- If you want, I can: (A) remove stray `fork` mentions from other files, or (B) generate a minimal governance policy file `.claude/guides/context-fork-guidelines.md` with explicit rules for when to fork.  

Generated on: 2026-08-19

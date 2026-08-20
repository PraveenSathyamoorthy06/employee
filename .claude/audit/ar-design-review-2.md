**One-line summary**
- Core runtime pieces exist, but several proposal items (LLM router, robust external .claude loading, per-request final-context persistence, improved caching, and end-to-end tests) are missing or partially implemented.

- agents/src/main/java/com/northstar/employee/config/ContextBuilder.java: implements assembly, deduplication, trimming, and writes `logs/final-context.txt` (overwrites).
- agents/src/main/java/com/northstar/employee/config/ContextLoader.java: reads classpath and filesystem, simple caching with last-modified checks.
- agents/src/main/java/com/northstar/employee/config/GuardrailLoader.java: loads compact guardrails from classpath `anthropic/guardrails.json`.
- agents/src/main/java/com/northstar/employee/config/ClaudeProperties.java: contains `rulesVersion` and defaults; values in application.yml.
- agents/src/main/java/com/northstar/employee/tool/ToolRouter.java: keyword-based router returning `RoutingDecision` with confidence but not used to narrow tools.
- agents/src/main/java/com/northstar/employee/tool/ToolRegistry.java: discovers and exposes tools; `toApiTools()` used in AgenticLoopService.
- agents/src/main/java/com/northstar/employee/service/AgenticLoopService.java: builds context via `ContextBuilder`, attaches all tools to requests, performs token accounting and loop logic.
- .claude/CLAUDE.md: repo-level authoring, recommends guardrails and router files.
- agents/src/main/resources/application.yml: runtime `claude` properties including `rules-version`.

Top risks / findings
- Guardrail drift: repo authoring vs runtime classpath copies may diverge; no preference to use repo .claude files at runtime.
- Tool exposure: all tools are attached to requests; `ToolRouter` exists but is not integrated to narrow `toApiTools()` before calls.
- Persistence/auditability: `ContextBuilder.persistContext` writes a single `logs/final-context.txt` file (overwritten) rather than per-request audited files with request IDs/timestamps.
- Router implementation: keyword-based and deterministic; missing LLM classifier and `.claude/router` rules integration.
- Cache & freshness: `ContextLoader` uses last-modified checks but lacks checksum-based cache invalidation or watch-based reloads.
- Tests: missing integration tests validating router → context assembly → tool narrowing → Anthropic call behavior.

Mandatory and high-priority gaps
1. Implement `ContextBuilder` (if missing) or enhance current implementation to meet layered architecture with robust ordering, deduplication, and size trimming. Evidence: contextManagement.txt references; runtime has a `ContextBuilder` but lacks some proposal features.
2. Add `rules-version` fingerprinting validation in runtime and tests (application.yml includes `rules-version`, ensure included in final contexts and checkable).
3. Integrate router to narrow tools attached to Anthropic requests; implement confidence-based fallback selection.

Recommended quick wins
- Persist assembled final context per request to `logs/final-context-{timestamp}-{requestId}.txt`.
- Update `GuardrailLoader` to prefer external guardrails when configured; fallback to classpath.
- Integrate `ToolRouter.classify(prompt)` early in `AgenticLoopService` and pass only selected `toApiTools()` to the Anthropic request when confidence >= configurable threshold.
- Emit structured audit record per request: loaded files, selected skills, selected tools, rules-version, final-context fingerprint, request ID.

Suggested implementation plan (short)
1. Persist per-request final context + request-id and timestamp.
2. Make guardrail loading pluggable (external .claude preferred).
3. Add router integration + confidence-based tool narrowing.
4. Add file caching with checksum-based reloads or WatchService.
5. Add integration tests for end-to-end behavior and a lightweight LLM-based router prototype.

Validation steps
- Run unit tests:
  mvn -f pom.xml test
- Start backend and call:
  curl http://localhost:8080/api/anthropic/guardrails
  curl http://localhost:8080/api/anthropic/tool-metadata

Files inspected (evidence)
- ContextBuilder.java
- ContextLoader.java
- GuardrailLoader.java
- ClaudeProperties.java
- ToolRouter.java
- ToolRegistry.java
- AgenticLoopService.java
- CLAUDE.md
- application.yml

Would you like me to:
- Draft the focused non-breaking patch now (persist per-request contexts, prefer external guardrails, integrate router with fallback), or
- Produce a detailed PR checklist and unit/integration test steps for your review?
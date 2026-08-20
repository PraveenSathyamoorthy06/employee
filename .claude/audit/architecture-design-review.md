# Architecture Design Review — Context Management Proposal

Source reviewed: `.claude/prompts/contextManagement.txt`

Scope: Verify that the repo implements the proposal's functional areas and identify gaps with evidence and recommendations.

Summary
- The repository contains several building blocks that align with the proposal: `ClaudeProperties`, `ContextLoader`, a `ToolRouter`, token accounting in `AgenticLoopService`, and a `ToolRegistry`. However, several key proposal features are partially or not implemented (ContextBuilder, router LLM with confidence-based selection, prompt fingerprinting, persistent final-context logging, rule-loading cache). Findings below are evidence-backed and prioritized.

Findings (JSON array)

[
  {
    "requirement": "Load configurations as Anthropic system context",
    "status": "PARTIAL",
    "confidence": 92,
    "evidence": [
      "agents/src/main/java/com/northstar/employee/config/ClaudeProperties.java",
      "agents/src/main/java/com/northstar/employee/config/ContextLoader.java"
    ],
    "finding": "Repo has configuration properties and a ContextLoader capable of reading classpath and filesystem rule files, with sane defaults.",
    "recommendation": "Enhance `ContextLoader` to log loaded file paths, persist the assembled final context for observability, and add structured error logging instead of swallowing exceptions.",
    "classification": "Recommended Gap"
  },

  {
    "requirement": "Layered Context Architecture / ContextBuilder",
    "status": "NOT_IMPLEMENTED",
    "confidence": 98,
    "evidence": [
      "No `ContextBuilder` or `buildContext` implementation found in source; only referenced in `.claude/prompts/contextManagement.txt`"
    ],
    "finding": "The proposal expects a `contextBuilder.buildContext(...)` to assemble Org/Project/Agent/Mode contexts. There is no implementation of a ContextBuilder to compose and deduplicate layers before the Anthropic call.",
    "recommendation": "Implement a `ContextBuilder` service that accepts (request, selectedSkill, selectedMode) and returns a deduplicated, ordered final system prompt. Add unit tests that verify ordering, deduplication, and size limits.",
    "classification": "Mandatory Gap"
  },

  {
    "requirement": "Router-based context selection (classifier + rules)",
    "status": "PARTIAL",
    "confidence": 90,
    "evidence": [
      "agents/src/main/java/com/northstar/employee/tool/ToolRouter.java",
      ".claude/prompts/contextManagement.txt (router specification)"
    ],
    "finding": "A simple keyword `ToolRouter` exists and returns tool selections based on prompt keywords, but the proposal calls for a small/fast router model that emits structured JSON (intent, mode, skills, confidence) and routing rules in `.claude/router/`.",
    "recommendation": "Replace or augment `ToolRouter` with a router stage: (a) a lightweight classifier (LLM or ML model) that emits structured classification including `confidence`, (b) a routing rules directory under `.claude/router/`, and (c) a capability for confidence-based fallback skills. Start by making ToolRouter pluggable and adding a rules-driven selector.",
    "classification": "Recommended Gap"
  },

  {
    "requirement": "Context size verification and token accounting before Anthropic call",
    "status": "PARTIAL",
    "confidence": 94,
    "evidence": [
      "agents/src/main/java/com/northstar/employee/service/AgenticLoopService.java" 
    ],
    "finding": "Agentic loop records token usage during iterations, but the proposal requests explicit pre-call context size logging, estimated token count, and fail/trim behavior if threshold exceeded.",
    "recommendation": "Add pre-call context size validation (characters and estimated tokens) in the ContextBuilder or caller, log a structured message, and implement configurable thresholds (fail early or trim non-critical sections).",
    "classification": "Recommended Gap"
  },

  {
    "requirement": "Prompt fingerprint validation (rules-version)",
    "status": "NOT_IMPLEMENTED",
    "confidence": 96,
    "evidence": [
      ".claude/prompts/contextManagement.txt (proposes `rules-version`), no code references found"
    ],
    "finding": "The prompts propose a `rules-version` marker to include in the assembled context and to validate runtime behavior. There is no implementation in runtime code to inject or verify a rules-version fingerprint.",
    "recommendation": "Add a `rulesVersion` property to `ClaudeProperties`, inject it into the assembled final prompt, and add a lightweight test that asks the model what `rules-version` is. Persist the fingerprint in logs for each request.",
    "classification": "Mandatory Gap"
  },

  {
    "requirement": "Operational logging and final-context persistence",
    "status": "PARTIAL",
    "confidence": 92,
    "evidence": [
      "agents/src/main/java/com/northstar/employee/service/AgenticLoopService.java",
      ".claude/prompts/contextManagement.txt (calls for `logs/final-context.txt`)"
    ],
    "finding": "Agentic loop has detailed iteration logging, but no centralized persistence of the exact final system prompt used for a particular Anthropic call.",
    "recommendation": "Write the assembled final prompt to a structured log or file (e.g., `logs/final-context-<timestamp>.txt`) while ensuring no secrets are included. Add request IDs to correlate logs with Anthropic requests.",
    "classification": "Recommended Gap"
  },

  {
    "requirement": "Exception handling for prompt loading",
    "status": "PARTIAL",
    "confidence": 93,
    "evidence": [
      "agents/src/main/java/com/northstar/employee/config/ContextLoader.java"
    ],
    "finding": "`ContextLoader.load(...)` handles classpath and filesystem locations and returns empty string on exception but currently swallows exceptions without structured logging or fallback strategies.",
    "recommendation": "Improve `ContextLoader` to catch specific exceptions (AccessDeniedException, NoSuchFileException, MalformedInputException), log structured warnings, and return a configurable fallback (e.g., minimal guardrails) rather than a silent empty string.",
    "classification": "Recommended Gap"
  },

  {
    "requirement": "Rule loading cache and change detection",
    "status": "NOT_IMPLEMENTED",
    "confidence": 95,
    "evidence": [
      "No cache or file-watch implementation discovered for loaded rule files"
    ],
    "finding": "The proposal recommends caching and checksum-based reloads for frequently read prompt files; the repo currently reads files on demand without caching.",
    "recommendation": "Implement a caching layer (in-memory with checksums) in `ContextLoader` with optional watch/reload on file change. Use `lastModified` or checksum to decide reloads.",
    "classification": "Recommended Gap"
  },

  {
    "requirement": "Auditability: log loaded files and selected skills/modes",
    "status": "PARTIAL",
    "confidence": 90,
    "evidence": [
      "ToolRegistry and ToolRouter implementations; prompts describe auditability needs"
    ],
    "finding": "Tool metadata exists and tools are registered, but code does not currently log the exact set of skill files and guardrails loaded for every request.",
    "recommendation": "Emit a structured audit record per request listing: loaded file paths, selected skills, selected tools, rules-version, final-context fingerprint, and request ID. Persist to logs or to a lightweight append-only store.",
    "classification": "Recommended Gap"
  }
]

Top 3 Mandatory / High priority gaps
1. Implement `ContextBuilder` to compose layered contexts (Mandatory Gap).  
2. Add `rules-version` fingerprinting and runtime validation (Mandatory Gap).  
3. Upgrade router to a rules-driven classifier with `confidence` and fallback skill selection (Recommended/Mandatory depending on risk tolerance).

Quick wins
- Persist assembled final context to logs (small change in the Anthropic request path).  
- Enhance `ContextLoader` to log which files were loaded and any read errors (non-invasive).  
- Make `ToolRouter` pluggable so an LLM/ML router can be introduced incrementally.

Suggested implementation plan (short)
1. Implement `ContextBuilder` service and unit tests.  
2. Add `rulesVersion` to `ClaudeProperties` and include it in final context; log it per request.  
3. Add pre-call context size validation and configurable thresholds.  
4. Make `ToolRouter` pluggable; prototype an LLM-based router that returns classification JSON plus confidence.  
5. Add lightweight file caching with checksum-based reloads in `ContextLoader`.

Files inspected for this review (evidence)
- agents/src/main/java/com/northstar/employee/config/ClaudeProperties.java
- agents/src/main/java/com/northstar/employee/config/ContextLoader.java
- agents/src/main/java/com/northstar/employee/tool/ToolRouter.java
- agents/src/main/java/com/northstar/employee/service/AgenticLoopService.java
- agents/src/main/resources/application.yml
- .claude/prompts/contextManagement.txt

Generated on: 2026-08-19

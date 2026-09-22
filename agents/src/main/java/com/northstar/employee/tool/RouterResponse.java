package com.northstar.employee.tool;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validated routing decision consumed by {@code AgenticLoopService}. {@code intent}, {@code
 * mode}, {@code skills}, {@code tools}, {@code confidence}, and {@code reason} keep their
 * original Phase 0 default semantics unchanged. Phase 1 additions:
 *
 * <ul>
 *   <li>{@code primaryAgent}/{@code secondaryAgents} — validated agent names (may be empty; no
 *       consumer wires these yet, per Phase 1 scope).
 *   <li>{@code contexts} — deliberately unvalidated free-form hints (Architecture Review Finding
 *       B1); only defensively size-bounded (Sanity Review F5), never checked against a known set.
 *   <li>{@code confidenceBreakdown} — optional per-dimension confidence, range-clamped to
 *       [0.0, 1.0] (Sanity Review F6); not consumed by any policy yet (Finding F1).
 *   <li>{@code schemaVersion} — defaults to {@code 1} (Finding B3).
 *   <li>{@code source} — {@code "llm"} or {@code "fallback"}, replacing the previous ad-hoc
 *       {@code reason} strings ({@code "llm-classifier"} / {@code "fallback-keyword"}) as the
 *       machine-readable signal of which path produced this response.
 * </ul>
 */
public record RouterResponse(
    String intent,
    String mode,
    List<String> skills,
    List<String> tools,
    double confidence,
    String reason,
    String primaryAgent,
    List<String> secondaryAgents,
    List<String> contexts,
    Map<String, Double> confidenceBreakdown,
    int schemaVersion,
    String source) {

  /** Defensive upper bound on unvalidated {@code contexts} entries (Sanity Review F5). */
  public static final int MAX_CONTEXTS = 20;

  public RouterResponse {
    intent = intent == null ? "unknown" : intent;
    mode = mode == null ? "default" : mode;
    skills = skills == null ? List.of() : List.copyOf(skills);
    tools = tools == null ? List.of() : List.copyOf(tools);
    confidence = Math.max(0.0, Math.min(1.0, confidence));
    reason = reason == null ? "" : reason;
    primaryAgent = primaryAgent == null ? "" : primaryAgent;
    secondaryAgents = secondaryAgents == null ? List.of() : List.copyOf(secondaryAgents);
    contexts =
        contexts == null
            ? List.of()
            : List.copyOf(contexts.subList(0, Math.min(contexts.size(), MAX_CONTEXTS)));
    confidenceBreakdown = clampBreakdown(confidenceBreakdown);
    schemaVersion = schemaVersion <= 0 ? 1 : schemaVersion;
    source = source == null || source.isBlank() ? "unknown" : source;
  }

  /** Convenience constructor preserving the exact six-argument Phase 0 call shape. */
  public RouterResponse(
      String intent, String mode, List<String> skills, List<String> tools, double confidence, String reason) {
    this(intent, mode, skills, tools, confidence, reason, "", List.of(), List.of(), Map.of(), 1, "unknown");
  }

  private static Map<String, Double> clampBreakdown(Map<String, Double> breakdown) {
    if (breakdown == null || breakdown.isEmpty()) {
      return Map.of();
    }
    Map<String, Double> clamped = new LinkedHashMap<>();
    breakdown.forEach((key, value) -> {
      double v = value == null ? 0.0 : value;
      clamped.put(key, Math.max(0.0, Math.min(1.0, v)));
    });
    return Map.copyOf(clamped);
  }
}

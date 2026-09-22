package com.northstar.employee.tool;

import java.util.List;
import java.util.Map;

/**
 * Unvalidated shape of a routing classification, as produced directly by either the LLM
 * classifier or the keyword fallback. Structural null-safety only (no unknown-name checks, no
 * confidence clamping, no size bounds) — {@link RoutingValidator} is the only place that turns
 * this into a trusted {@link RouterResponse}. Kept separate from {@code RouterResponse} so a
 * caller can never mistake raw, unchecked model output for validated routing data.
 */
public record RawRoutingOutput(
    String intent,
    String primaryAgent,
    List<String> secondaryAgents,
    List<String> skills,
    List<String> tools,
    String mode,
    List<String> contexts,
    double confidence,
    Map<String, Double> confidenceBreakdown,
    String reason,
    String source) {

  public RawRoutingOutput {
    secondaryAgents = secondaryAgents == null ? List.of() : List.copyOf(secondaryAgents);
    skills = skills == null ? List.of() : List.copyOf(skills);
    tools = tools == null ? List.of() : List.copyOf(tools);
    contexts = contexts == null ? List.of() : List.copyOf(contexts);
    confidenceBreakdown = confidenceBreakdown == null ? Map.of() : Map.copyOf(confidenceBreakdown);
  }
}

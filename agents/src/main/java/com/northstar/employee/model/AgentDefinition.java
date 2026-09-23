package com.northstar.employee.model;

import java.util.List;

/**
 * Parsed frontmatter of a {@code .claude/agents/<name>.agent.md} file. {@code isDefault} is
 * plumbing for a future default-agent resolution (Phase 2 WP4's {@code RoutingPlanValidatorImpl}
 * acceptance criterion 8) — no agent currently sets {@code is_default: true}, so it is always
 * {@code false} today; that designation is a product decision out of WP1's scope.
 */
public record AgentDefinition(
    String name,
    String type,
    String description,
    List<String> delegatesTo,
    List<String> handoffFrom,
    List<String> allowedTools,
    List<String> restrictedTools,
    boolean isDefault) {
  public AgentDefinition {
    name = name == null ? "" : name.trim();
    type = type == null ? "agent" : type.trim();
    description = description == null ? "" : description.trim();
    delegatesTo = delegatesTo == null ? List.of() : List.copyOf(delegatesTo);
    handoffFrom = handoffFrom == null ? List.of() : List.copyOf(handoffFrom);
    allowedTools = allowedTools == null ? List.of() : List.copyOf(allowedTools);
    restrictedTools = restrictedTools == null ? List.of() : List.copyOf(restrictedTools);
  }
}

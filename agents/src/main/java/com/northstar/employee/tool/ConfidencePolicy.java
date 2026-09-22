package com.northstar.employee.tool;

import com.northstar.employee.config.ClaudeProperties;
import org.springframework.stereotype.Component;

/**
 * Extracts the confidence-gated tool-narrowing check that previously lived, duplicated, at two
 * call sites in {@code AgenticLoopService} ({@code confidence >= 0.75 && !tools.isEmpty()}).
 * Threshold now configurable via {@code claude.router.confidence-threshold}, defaulting to
 * {@code 0.75} so behavior is unchanged unless explicitly overridden.
 */
@Component
public class ConfidencePolicy {

  private final double threshold;

  public ConfidencePolicy(ClaudeProperties claudeProperties) {
    this.threshold = claudeProperties.router().confidenceThreshold();
  }

  public ConfidenceTier tierFor(double confidence) {
    return confidence >= threshold ? ConfidenceTier.HIGH : ConfidenceTier.LOW;
  }

  /** Whether the tool set sent to Claude should be narrowed to {@code response.tools()}. */
  public boolean shouldNarrowTools(RouterResponse response) {
    ConfidenceTier tier = tierFor(response.confidence());
    return switch (tier) {
      case HIGH -> !response.tools().isEmpty();
      case LOW -> false;
    };
  }
}

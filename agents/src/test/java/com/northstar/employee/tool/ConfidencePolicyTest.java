package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.config.ClaudeProperties;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConfidencePolicyTest {

  @Test
  void defaultThresholdMatchesPreP1HardcodedValue() {
    ConfidencePolicy policy = policyWithThreshold(0);

    assertEquals(ConfidenceTier.HIGH, policy.tierFor(0.75));
    assertEquals(ConfidenceTier.LOW, policy.tierFor(0.74));
  }

  @Test
  void explicitThresholdOverridesDefault() {
    ConfidencePolicy policy = policyWithThreshold(0.9);

    assertEquals(ConfidenceTier.LOW, policy.tierFor(0.8));
    assertEquals(ConfidenceTier.HIGH, policy.tierFor(0.9));
  }

  @Test
  void shouldNarrowToolsIsTrueOnlyForHighConfidenceWithNonEmptyTools() {
    ConfidencePolicy policy = policyWithThreshold(0);

    RouterResponse highWithTools = response(0.9, List.of("search_employee"));
    RouterResponse highWithNoTools = response(0.9, List.of());
    RouterResponse low = response(0.1, List.of("search_employee"));

    assertTrue(policy.shouldNarrowTools(highWithTools));
    assertFalse(policy.shouldNarrowTools(highWithNoTools));
    assertFalse(policy.shouldNarrowTools(low));
  }

  private ConfidencePolicy policyWithThreshold(double threshold) {
    ClaudeProperties.Router router = new ClaudeProperties.Router(null, null, null, null, threshold);
    ClaudeProperties properties =
        new ClaudeProperties(null, null, null, null, null, null, null, null, router, null);
    return new ConfidencePolicy(properties);
  }

  private RouterResponse response(double confidence, List<String> tools) {
    return new RouterResponse(
        "intent", "execution", List.of("employee-search"), tools, confidence, "reason",
        "", List.of(), List.of(), Map.of(), 1, "fallback");
  }
}

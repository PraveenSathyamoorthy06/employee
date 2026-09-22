package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RouterResponseTest {

  @Test
  void negativeConfidenceClampsToZero() {
    RouterResponse response = response(-0.4);

    assertEquals(0.0, response.confidence());
  }

  @Test
  void confidenceAboveOneClampsToOne() {
    RouterResponse response = response(1.7);

    assertEquals(1.0, response.confidence());
  }

  @Test
  void confidenceWithinRangeIsUnchanged() {
    RouterResponse response = response(0.42);

    assertEquals(0.42, response.confidence());
  }

  private RouterResponse response(double confidence) {
    return new RouterResponse(
        "intent", "execution", List.of("employee-search"), List.of(), confidence, "reason",
        "", List.of(), List.of(), Map.of(), 1, "fallback");
  }
}

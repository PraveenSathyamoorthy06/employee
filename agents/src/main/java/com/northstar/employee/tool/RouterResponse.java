package com.northstar.employee.tool;

import java.util.List;

public record RouterResponse(
    String intent,
    String mode,
    List<String> skills,
    List<String> tools,
    double confidence,
    String reason
) {
  public RouterResponse {
    intent = intent == null ? "unknown" : intent;
    mode = mode == null ? "default" : mode;
    skills = skills == null ? List.of() : List.copyOf(skills);
    tools = tools == null ? List.of() : List.copyOf(tools);
    confidence = confidence < 0 ? 0.0 : confidence;
    reason = reason == null ? "" : reason;
  }
}

package com.northstar.employee.model;

/**
 * @param model Claude model id to use for this request, or {@code null}/blank to fall
 *     back to the server-configured default ({@code anthropic.model}).
 */
public record AgentReplyRequest(
    String prompt,
    String selectedDepartment,
    String model
) {
  public AgentReplyRequest {
    if (prompt == null || prompt.isBlank()) {
      throw new IllegalArgumentException("Prompt cannot be null or empty");
    }
    if (selectedDepartment == null || selectedDepartment.isBlank()) {
      throw new IllegalArgumentException("Selected department cannot be null or empty");
    }
  }

  public AgentReplyRequest(String prompt, String selectedDepartment) {
    this(prompt, selectedDepartment, null);
  }
}

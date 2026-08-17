package com.northstar.employee.model;

public record AgentReplyResponse(
    String reply,
    String department,
    boolean success
) {
  public AgentReplyResponse {
    if (reply == null || reply.isBlank()) {
      throw new IllegalArgumentException("Reply cannot be null or empty");
    }
    if (department == null || department.isBlank()) {
      throw new IllegalArgumentException("Department cannot be null or empty");
    }
  }
}

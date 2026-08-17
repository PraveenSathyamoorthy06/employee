package com.northstar.employee.model;

/** One progress update from the agentic loop, streamed to the frontend over RSocket. */
public record AgentStreamEvent(
    EventType type,
    int iteration,
    String toolName,
    String toolUseId,
    String content,
    boolean isError,
    String department,
    boolean finalEvent
) {
  public enum EventType { TOOL_CALL, TOOL_RESULT, ASSISTANT_TEXT, END_TURN, ERROR }

  public static AgentStreamEvent toolCall(int iteration, String toolName, String toolUseId, String department) {
    return new AgentStreamEvent(EventType.TOOL_CALL, iteration, toolName, toolUseId, null, false, department, false);
  }

  public static AgentStreamEvent toolResult(
      int iteration, String toolName, String toolUseId, String content, boolean isError, String department) {
    return new AgentStreamEvent(
        EventType.TOOL_RESULT, iteration, toolName, toolUseId, content, isError, department, false);
  }

  public static AgentStreamEvent assistantText(int iteration, String content, String department) {
    return new AgentStreamEvent(EventType.ASSISTANT_TEXT, iteration, null, null, content, false, department, false);
  }

  public static AgentStreamEvent endTurn(int iteration, String content, String department) {
    return new AgentStreamEvent(EventType.END_TURN, iteration, null, null, content, false, department, true);
  }

  public static AgentStreamEvent error(int iteration, String content, String department) {
    return new AgentStreamEvent(EventType.ERROR, iteration, null, null, content, true, department, true);
  }
}

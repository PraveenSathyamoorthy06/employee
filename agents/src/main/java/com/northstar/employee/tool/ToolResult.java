package com.northstar.employee.tool;

/**
 * Outcome of executing a {@link Tool}, ready to be sent back to Claude as a
 * {@code tool_result} content block.
 */
public record ToolResult(String content, boolean isError) {

  public ToolResult {
    if (content == null || content.isBlank()) {
      throw new IllegalArgumentException("Tool result content cannot be null or empty");
    }
  }

  public static ToolResult success(String content) {
    return new ToolResult(content, false);
  }

  public static ToolResult error(String message) {
    return new ToolResult(message, true);
  }
}

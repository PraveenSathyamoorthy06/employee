package com.northstar.employee.enums;

/** Mirrors the Claude API's {@code tool_choice.type} discriminator. */
public enum ToolChoiceType {
  /** Claude decides whether to use tools (API default). */
  AUTO("auto"),
  /** Claude must use at least one tool. */
  ANY("any"),
  /** Claude must use the specifically named tool. */
  TOOL("tool"),
  /** Claude cannot use tools. */
  NONE("none");

  private final String apiValue;

  ToolChoiceType(String apiValue) {
    this.apiValue = apiValue;
  }

  public String getApiValue() {
    return apiValue;
  }
}

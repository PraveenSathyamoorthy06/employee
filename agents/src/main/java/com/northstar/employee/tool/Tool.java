package com.northstar.employee.tool;

import java.util.List;
import java.util.Map;

/**
 * A tool Claude can call during the agentic loop. Implementations register themselves
 * as Spring beans and are picked up automatically by {@link ToolRegistry} — no other
 * wiring is required to add a new tool.
 */
public interface Tool {

  /** Unique tool name, referenced by Claude in {@code tool_use} blocks. */
  String getName();

  /** Description shown to Claude — should state clearly when to call this tool. */
  String getDescription();

  /** JSON-schema {@code properties} map describing the tool's input parameters. */
  Map<String, Object> getInputSchema();

  /** Names of the required entries in {@link #getInputSchema()}. */
  List<String> getRequiredParameters();

  /** Executes the tool against the parsed {@code tool_use} input. */
  ToolResult execute(Map<String, Object> input);
}

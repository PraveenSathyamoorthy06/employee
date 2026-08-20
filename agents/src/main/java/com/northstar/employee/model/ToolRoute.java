package com.northstar.employee.model;

import com.northstar.employee.tool.Tool;
import java.util.List;

public record ToolRoute(List<Tool> tools, String reason) {
  public ToolRoute {
    tools = tools == null ? List.of() : List.copyOf(tools);
    reason = reason == null ? "" : reason;
  }
}

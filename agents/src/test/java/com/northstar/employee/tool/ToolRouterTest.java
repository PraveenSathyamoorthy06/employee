package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

import com.northstar.employee.model.RoutingDecision;

class ToolRouterTest {

  @Test
  void routesEmployeeQueriesToEmployeeSkill() {
    ToolRouter router = new ToolRouter(new ToolRegistry(List.of(
        new TestTool("search_employee", "Search for an employee."),
        new TestTool("get_department_info", "Look up department info."),
        new TestTool("get_open_position", "Look up open positions.")
    )));

    RoutingDecision decision = router.classify("Who is Alice Smith?");

    assertEquals("employee-search", decision.skill());
    assertEquals("execution", decision.mode());
    assertTrue(decision.confidence() >= 0.8);
    assertTrue(decision.tools().stream().anyMatch(tool -> tool.getName().equals("search_employee")));
  }

  @Test
  void fallsBackToExecutionModeForUnknownQueries() {
    ToolRouter router = new ToolRouter(new ToolRegistry(List.of(
        new TestTool("search_employee", "Search for an employee."),
        new TestTool("get_department_info", "Look up department info."),
        new TestTool("get_open_position", "Look up open positions.")
    )));

    RoutingDecision decision = router.classify("Tell me about the company.");

    assertEquals("execution", decision.mode());
    assertTrue(decision.confidence() <= 0.8);
  }

  private static final class TestTool implements Tool {
    private final String name;
    private final String description;

    private TestTool(String name, String description) {
      this.name = name;
      this.description = description;
    }

    @Override
    public String getName() {
      return name;
    }

    @Override
    public String getDescription() {
      return description;
    }

    @Override
    public java.util.Map<String, Object> getInputSchema() {
      return java.util.Map.of();
    }

    @Override
    public java.util.List<String> getRequiredParameters() {
      return java.util.List.of();
    }

    @Override
    public ToolResult execute(java.util.Map<String, Object> input) {
      return ToolResult.success("ok");
    }
  }
}

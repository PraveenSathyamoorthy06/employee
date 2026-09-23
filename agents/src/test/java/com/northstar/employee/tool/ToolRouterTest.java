package com.northstar.employee.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.northstar.employee.model.ToolRoute;
import java.util.List;
import org.junit.jupiter.api.Test;

class ToolRouterTest {

  @Test
  void routesEmployeeQueriesToEmployeeSkill() {
    ToolRouter router = new ToolRouter(new ToolRegistry(List.of(
        new TestTool("search_employee", "Search for an employee."),
        new TestTool("get_department_info", "Look up department info."),
        new TestTool("get_open_position", "Look up open positions.")
    )));

    RouterResponse response = router.classify("Who is Alice Smith?");

    assertEquals("employee-search", response.skills().get(0));
    assertEquals("execution", response.mode());
    assertTrue(response.confidence() >= 0.8);
    assertTrue(response.tools().contains("search_employee"));
  }

  @Test
  void fallsBackToExecutionModeForUnknownQueries() {
    ToolRouter router = new ToolRouter(new ToolRegistry(List.of(
        new TestTool("search_employee", "Search for an employee."),
        new TestTool("get_department_info", "Look up department info."),
        new TestTool("get_open_position", "Look up open positions.")
    )));

    RouterResponse response = router.classify("Tell me about the company.");

    assertEquals("execution", response.mode());
    assertTrue(response.confidence() <= 0.8);
  }

  /**
   * WP2 Acceptance Criteria #4: LLM path and fallback path must return identical types.
   * {@code ToolRouter.classify()} is the fallback path's entry point; this pins its return type
   * to {@link RouterResponse} so it can never silently regress back to the retired {@code
   * RoutingDecision} shape.
   */
  @Test
  void classifyReturnsRouterResponseNotRoutingDecision() {
    ToolRouter router = new ToolRouter(new ToolRegistry(List.of(
        new TestTool("search_employee", "Search for an employee."))));

    RouterResponse response = router.classify("Who is Alice Smith?");

    assertEquals(RouterResponse.class, response.getClass());
  }

  /**
   * WP2 Acceptance Criteria #5: {@code RoutingDecision} has zero call sites. {@code route()} must
   * still resolve real {@link Tool} instances (not just names) from the registry now that {@code
   * classify()} hands it a name-only {@link RouterResponse}.
   */
  @Test
  void routeResolvesToolInstancesFromRouterResponseNames() {
    ToolRouter router = new ToolRouter(new ToolRegistry(List.of(
        new TestTool("search_employee", "Search for an employee."),
        new TestTool("get_department_info", "Look up department info."),
        new TestTool("get_open_position", "Look up open positions.")
    )));

    ToolRoute route = router.route("Who is Alice Smith?");

    assertTrue(route.tools().stream().anyMatch(tool -> tool.getName().equals("search_employee")));
    assertTrue(route.reason().contains("employee-search"));
  }

  @Test
  void classifyOnEmptyPromptReturnsRouterResponse() {
    ToolRouter router = new ToolRouter(new ToolRegistry(List.of(
        new TestTool("search_employee", "Search for an employee."))));

    RouterResponse response = router.classify("");

    assertEquals("unknown", response.intent());
    assertEquals("execution", response.mode());
    assertEquals(0.0, response.confidence());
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

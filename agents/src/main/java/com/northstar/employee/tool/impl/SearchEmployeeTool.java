package com.northstar.employee.tool.impl;

import com.northstar.employee.model.Employee;
import com.northstar.employee.service.OrganizationDataService;
import com.northstar.employee.tool.Tool;
import com.northstar.employee.tool.ToolResult;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Looks up an employee's role, location, status, and department by name. */
@Component
public class SearchEmployeeTool implements Tool {

  private static final Logger log = LoggerFactory.getLogger(SearchEmployeeTool.class);

  private final OrganizationDataService organizationDataService;

  public SearchEmployeeTool(OrganizationDataService organizationDataService) {
    this.organizationDataService = organizationDataService;
  }

  @Override
  public String getName() {
    return "search_employee";
  }

  @Override
  public String getDescription() {
    return "Look up an employee by name and return their role, location, status, and "
        + "department. Call this when the user asks about a specific person.";
  }

  @Override
  public Map<String, Object> getInputSchema() {
    return Map.of(
        "name", Map.of(
            "type", "string",
            "description", "Full or partial name of the employee to look up"));
  }

  @Override
  public List<String> getRequiredParameters() {
    return List.of("name");
  }

  @Override
  public ToolResult execute(Map<String, Object> input) {
    String name = String.valueOf(input.get("name"));
    log.info("search_employee tool invoked for name='{}'", name);
    try {
      Employee employee = organizationDataService.getEmployeeByName(name);
      log.debug("Employee resolved: {}", employee.name());
      return ToolResult.success(String.format(
          "%s is a %s based in %s, currently %s, in the %s department.",
          employee.name(),
          employee.role(),
          employee.location(),
          employee.status().getValue(),
          employee.department().getDisplayName()));
    } catch (IllegalArgumentException e) {
      log.warn("search_employee failed for name='{}': {}", name, e.getMessage());
      return ToolResult.error(e.getMessage());
    }
  }
}

package com.northstar.employee.tool.impl;

import com.northstar.employee.model.DepartmentInfo;
import com.northstar.employee.service.OrganizationDataService;
import com.northstar.employee.tool.Tool;
import com.northstar.employee.tool.ToolResult;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Looks up lead, headcount, budget, open positions, and engagement for a department. */
@Component
public class GetDepartmentInfoTool implements Tool {

  private static final Logger log = LoggerFactory.getLogger(GetDepartmentInfoTool.class);

  private final OrganizationDataService organizationDataService;

  public GetDepartmentInfoTool(OrganizationDataService organizationDataService) {
    this.organizationDataService = organizationDataService;
  }

  @Override
  public String getName() {
    return "get_department_info";
  }

  @Override
  public String getDescription() {
    return "Get the lead, headcount, budget, open positions, and engagement score for a "
        + "department. Call this when the user asks who leads a department, its budget, "
        + "headcount, or engagement. Valid departmentId values: hr, finance, delivery, "
        + "engineering, operations.";
  }

  @Override
  public Map<String, Object> getInputSchema() {
    return Map.of(
        "departmentId", Map.of(
            "type", "string",
            "description", "Department identifier: hr, finance, delivery, engineering, or operations"));
  }

  @Override
  public List<String> getRequiredParameters() {
    return List.of("departmentId");
  }

  @Override
  public ToolResult execute(Map<String, Object> input) {
    String departmentId = String.valueOf(input.get("departmentId"));
    log.info("get_department_info tool invoked for departmentId='{}'", departmentId);
    try {
      DepartmentInfo info = organizationDataService.getDepartmentByName(departmentId);
      log.debug("Department info resolved: {}", info.department());
      return ToolResult.success(String.format(
          "%s is led by %s, with %d employees, a %s budget, %d open positions, "
              + "and an engagement score of %d%%.",
          info.department().getDisplayName(),
          info.lead(),
          info.headcount(),
          info.budget(),
          info.openPositions(),
          info.engagement()));
    } catch (IllegalArgumentException e) {
      log.warn("get_department_info failed for departmentId='{}': {}", departmentId, e.getMessage());
      return ToolResult.error(e.getMessage());
    }
  }
}

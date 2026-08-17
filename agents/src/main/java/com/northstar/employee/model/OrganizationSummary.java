package com.northstar.employee.model;

public record OrganizationSummary(
    int totalEmployees,
    int departments,
    int activeProjects,
    String focusMetric
) {
  public OrganizationSummary {
    if (totalEmployees < 0) {
      throw new IllegalArgumentException("Total employees cannot be negative");
    }
    if (departments <= 0) {
      throw new IllegalArgumentException("Departments must be greater than zero");
    }
    if (activeProjects < 0) {
      throw new IllegalArgumentException("Active projects cannot be negative");
    }
    if (focusMetric == null || focusMetric.isBlank()) {
      throw new IllegalArgumentException("Focus metric cannot be null or empty");
    }
  }
}

package com.northstar.employee.model;

import com.northstar.employee.enums.Department;
import java.util.List;

public record DepartmentInfo(
    Department department,
    String lead,
    int headcount,
    String budget,
    int openPositions,
    int engagement,
    List<Employee> employees
) {
  public DepartmentInfo {
    if (department == null) {
      throw new IllegalArgumentException("Department cannot be null");
    }
    if (lead == null || lead.isBlank()) {
      throw new IllegalArgumentException("Department lead cannot be null or empty");
    }
    if (headcount < 0) {
      throw new IllegalArgumentException("Headcount cannot be negative");
    }
    if (budget == null || budget.isBlank()) {
      throw new IllegalArgumentException("Budget cannot be null or empty");
    }
    if (openPositions < 0) {
      throw new IllegalArgumentException("Open positions cannot be negative");
    }
    if (engagement < 0 || engagement > 100) {
      throw new IllegalArgumentException("Engagement must be between 0 and 100");
    }
    if (employees == null) {
      throw new IllegalArgumentException("Employees list cannot be null");
    }
  }
}

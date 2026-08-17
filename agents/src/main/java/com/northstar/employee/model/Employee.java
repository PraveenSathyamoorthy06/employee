package com.northstar.employee.model;

import com.northstar.employee.enums.EmployeeStatus;
import com.northstar.employee.enums.Department;

public record Employee(
    String name,
    String role,
    String location,
    EmployeeStatus status,
    Department department
) {
  public Employee {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Employee name cannot be null or empty");
    }
    if (role == null || role.isBlank()) {
      throw new IllegalArgumentException("Employee role cannot be null or empty");
    }
    if (location == null || location.isBlank()) {
      throw new IllegalArgumentException("Employee location cannot be null or empty");
    }
    if (status == null) {
      throw new IllegalArgumentException("Employee status cannot be null");
    }
    if (department == null) {
      throw new IllegalArgumentException("Employee department cannot be null");
    }
  }
}

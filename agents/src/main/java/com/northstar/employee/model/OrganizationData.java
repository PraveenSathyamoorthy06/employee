package com.northstar.employee.model;

import java.util.List;

public record OrganizationData(
    String organizationName,
    String region,
    String business,
    OrganizationSync sync,
    OrganizationSummary summary,
    List<DepartmentInfo> departments
) {
  public OrganizationData {
    if (organizationName == null || organizationName.isBlank()) {
      throw new IllegalArgumentException("Organization name cannot be null or empty");
    }
    if (region == null || region.isBlank()) {
      throw new IllegalArgumentException("Region cannot be null or empty");
    }
    if (business == null || business.isBlank()) {
      throw new IllegalArgumentException("Business cannot be null or empty");
    }
    if (sync == null) {
      throw new IllegalArgumentException("Sync information cannot be null");
    }
    if (summary == null) {
      throw new IllegalArgumentException("Summary cannot be null");
    }
    if (departments == null || departments.isEmpty()) {
      throw new IllegalArgumentException("Departments list cannot be null or empty");
    }
  }
}

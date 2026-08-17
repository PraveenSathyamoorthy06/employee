package com.northstar.employee.model;

import java.time.Instant;

public record OrganizationSync(
    String source,
    Instant lastUpdated,
    String status
) {
  public OrganizationSync {
    if (source == null || source.isBlank()) {
      throw new IllegalArgumentException("Source cannot be null or empty");
    }
    if (lastUpdated == null) {
      throw new IllegalArgumentException("Last updated cannot be null");
    }
    if (status == null || status.isBlank()) {
      throw new IllegalArgumentException("Status cannot be null or empty");
    }
  }
}

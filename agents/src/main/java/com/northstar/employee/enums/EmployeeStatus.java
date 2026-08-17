package com.northstar.employee.enums;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum EmployeeStatus {
  AVAILABLE("available"),
  IN_REVIEW("in-review"),
  ON_LEAVE("on-leave"),
  INACTIVE("inactive");

  private static final Logger log = LoggerFactory.getLogger(EmployeeStatus.class);

  private final String value;

  EmployeeStatus(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  public static EmployeeStatus fromValue(String value) {
    for (EmployeeStatus status : EmployeeStatus.values()) {
      if (status.value.equals(value)) {
        return status;
      }
    }
    log.debug("Unable to resolve employee status for value '{}'", value);
    throw new IllegalArgumentException("Unknown employee status: " + value);
  }
}

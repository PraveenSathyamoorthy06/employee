package com.northstar.employee.enums;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum Department {
  HR("hr", "HR", "Talent acquisition and workforce wellbeing"),
  FINANCE("finance", "Finance", "Forecasting, cost controls, and billing oversight"),
  DELIVERY("delivery", "Delivery", "Program execution and client delivery health"),
  ENGINEERING("engineering", "Engineering", "Platform reliability, AI tooling, and system integration"),
  OPERATIONS("operations", "Operations", "Service quality, SLA, and logistics orchestration");

  private static final Logger log = LoggerFactory.getLogger(Department.class);

  private final String id;
  private final String displayName;
  private final String focus;

  Department(String id, String displayName, String focus) {
    this.id = id;
    this.displayName = displayName;
    this.focus = focus;
  }

  public String getId() {
    return id;
  }

  public String getDisplayName() {
    return displayName;
  }

  public String getFocus() {
    return focus;
  }

  public static Department fromId(String id) {
    for (Department dept : Department.values()) {
      if (dept.id.equals(id)) {
        return dept;
      }
    }
    log.debug("Unable to resolve department for id '{}'", id);
    throw new IllegalArgumentException("Unknown department: " + id);
  }

}

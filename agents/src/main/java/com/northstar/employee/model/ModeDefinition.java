package com.northstar.employee.model;

import java.util.Map;

public record ModeDefinition(String name, String type, String description, Map<String, Object> defaults) {
  public ModeDefinition {
    name = name == null ? "" : name.trim();
    type = type == null ? "mode" : type.trim();
    description = description == null ? "" : description.trim();
    defaults = defaults == null ? Map.of() : Map.copyOf(defaults);
  }
}

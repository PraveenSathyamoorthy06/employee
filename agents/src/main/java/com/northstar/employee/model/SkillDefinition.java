package com.northstar.employee.model;

import java.util.List;

public record SkillDefinition(String name, String type, String description, List<String> tags) {
  public SkillDefinition {
    name = name == null ? "" : name.trim();
    type = type == null ? "skill" : type.trim();
    description = description == null ? "" : description.trim();
    tags = tags == null ? List.of() : List.copyOf(tags);
  }
}

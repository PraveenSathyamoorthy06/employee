package com.northstar.employee.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "claude")
public record ClaudeProperties(
    String model,
    List<String> models,
    String orgRulesPath,
    String projectRulesPath,
    String rulesVersion) {
  public ClaudeProperties {
    model = (model == null || model.isBlank()) ? "claude-opus-5" : model;
    models = (models == null || models.isEmpty()) ? List.of("claude-opus-5") : List.copyOf(models);
    orgRulesPath =
        (orgRulesPath == null || orgRulesPath.isBlank())
            ? "../.claude/guardrails/data-access.md"
            : orgRulesPath;
    projectRulesPath =
        (projectRulesPath == null || projectRulesPath.isBlank())
            ? "../.claude/guardrails/response-format.md"
            : projectRulesPath;
    rulesVersion = (rulesVersion == null || rulesVersion.isBlank()) ? "employee-ai-v1" : rulesVersion;
  }
}

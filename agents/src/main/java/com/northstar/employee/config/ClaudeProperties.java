package com.northstar.employee.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "claude")
public record ClaudeProperties(
    String model,
    List<String> models,
    String routerModel,
    String orgRulesPath,
    String projectRulesPath,
    String rulesVersion,
    OrgRules orgRules,
    Validation validation) {

  /**
   * Kill switch for the Phase 0 Work Item 1 getOrgRules() directory-loading fix. Defaults to
   * disabled so the pre-fix behavior (empty string when {@code orgRulesPath} is a directory) is
   * unchanged until an operator opts in via {@code claude.org-rules.enabled: true}.
   */
  public record OrgRules(boolean enabled) {}

  /**
   * Phase 0 Work Item 5 startup validation config. {@code enabled} is the kill switch (default
   * on); {@code mode} is {@code warn-only} (default, log and continue) or {@code strict} (fail
   * startup). {@code local}/{@code test} Spring profiles are pinned to warn-only regardless of
   * this value — see {@code StartupValidator}. Do not flip to strict fleet-wide without a
   * canary/rolling verification pass first.
   */
  public record Validation(boolean enabled, String mode) {}

  public ClaudeProperties {
    model = (model == null || model.isBlank()) ? "claude-opus-5" : model;
    models = (models == null || models.isEmpty()) ? List.of("claude-opus-5") : List.copyOf(models);
    // Default preserves RouterService's pre-Phase-0 behavior exactly (env var, then this
    // hardcoded default) so leaving claude.router-model unset changes nothing in production.
    routerModel =
        (routerModel == null || routerModel.isBlank())
            ? System.getenv().getOrDefault("CLAUDE_MODEL", "claude-opus-5")
            : routerModel;
    orgRulesPath =
        (orgRulesPath == null || orgRulesPath.isBlank())
            ? "../.claude/guardrails/data-access.md"
            : orgRulesPath;
    projectRulesPath =
        (projectRulesPath == null || projectRulesPath.isBlank())
            ? "../.claude/guardrails/response-format.md"
            : projectRulesPath;
    rulesVersion = (rulesVersion == null || rulesVersion.isBlank()) ? "employee-ai-v1" : rulesVersion;
    orgRules = (orgRules == null) ? new OrgRules(false) : orgRules;
    validation =
        (validation == null)
            ? new Validation(true, "warn-only")
            : new Validation(
                validation.enabled(),
                (validation.mode() == null || validation.mode().isBlank()) ? "warn-only" : validation.mode());
  }
}

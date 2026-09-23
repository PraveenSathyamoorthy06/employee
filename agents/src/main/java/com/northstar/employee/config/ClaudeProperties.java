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
    Validation validation,
    Router router,
    Skills skills) {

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

  /**
   * Phase 1 config for {@code IntentRouterService} and its supporting {@code RoutingValidator} /
   * {@code ConfidencePolicy}. All paths default to the existing repo-local {@code .claude/}
   * layout, resolved the same way as {@code orgRulesPath} (relative to {@code app.repo-root}).
   * {@code confidenceThreshold} defaults to {@code 0.75}, the exact value previously hardcoded
   * at both call sites in {@code AgenticLoopService} — unset, this changes nothing.
   */
  public record Router(
      String promptPath, String agentsPath, String modesPath, String skillsPath, double confidenceThreshold) {
    public Router {
      promptPath =
          (promptPath == null || promptPath.isBlank())
              ? "../.claude/prompts/intent-router-system.txt"
              : promptPath;
      agentsPath = (agentsPath == null || agentsPath.isBlank()) ? "../.claude/agents" : agentsPath;
      modesPath = (modesPath == null || modesPath.isBlank()) ? "../.claude/modes" : modesPath;
      skillsPath = (skillsPath == null || skillsPath.isBlank()) ? "../.claude/skills" : skillsPath;
      confidenceThreshold = confidenceThreshold <= 0 ? 0.75 : confidenceThreshold;
    }
  }

  /**
   * Phase 2 WP1 config: domain scope for {@code SkillRegistry}. `.claude/skills/` also holds the
   * 12 architecture-discovery meta-skills (see {@code catalog/skills.md}); this allowlist keeps
   * those out of anything the HR-runtime registry exposes, without hardcoding skill names in
   * Java. Defaults to the four existing Northstar HR business skills, so leaving
   * {@code claude.skills.domain-allowlist} unset changes nothing.
   */
  public record Skills(List<String> domainAllowlist) {
    public Skills {
      domainAllowlist =
          (domainAllowlist == null || domainAllowlist.isEmpty())
              ? List.of("employee-search", "org-comparison", "manager-insights", "workforce-analytics")
              : List.copyOf(domainAllowlist);
    }
  }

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
    router = (router == null) ? new Router(null, null, null, null, 0) : router;
    skills = (skills == null) ? new Skills(null) : skills;
  }
}

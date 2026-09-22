package com.northstar.employee.config;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Phase 0 Work Item 5: validates that configured context-source paths resolve to something on
 * disk before the app starts serving traffic. Controlled by {@code claude.validation.enabled}
 * (kill switch, default on) and {@code claude.validation.mode} ({@code warn-only} default, or
 * {@code strict}). {@code local}/{@code test} profiles are pinned to warn-only regardless of the
 * configured mode. Do not flip to strict fleet-wide without a canary/rolling verification pass
 * first (sanity review Must-Fix #2) — this class validates a single instance at startup only.
 */
@Component
public class StartupValidator {
  private static final Logger log = LoggerFactory.getLogger(StartupValidator.class);
  private static final Set<String> WARN_ONLY_PROFILES = Set.of("local", "test");

  private final ClaudeProperties claudeProperties;
  private final AppProperties appProperties;
  private final Environment environment;

  public StartupValidator(ClaudeProperties claudeProperties, AppProperties appProperties, Environment environment) {
    this.claudeProperties = claudeProperties;
    this.appProperties = appProperties;
    this.environment = environment;
  }

  @EventListener(ApplicationReadyEvent.class)
  public void validate() {
    if (!claudeProperties.validation().enabled()) {
      log.info("Startup validation disabled via claude.validation.enabled=false; skipping.");
      return;
    }

    List<String> problems = collectProblems();
    if (problems.isEmpty()) {
      log.info(
          "Startup validation passed: repo-root={}, org-rules-path={}, project-rules-path={}",
          appProperties.repoRootPath(),
          claudeProperties.orgRulesPath(),
          claudeProperties.projectRulesPath());
      return;
    }

    String message = "Startup validation found " + problems.size() + " issue(s): " + String.join("; ", problems);
    if (isWarnOnly()) {
      log.warn("{} (mode=warn-only; continuing startup)", message);
    } else {
      log.error("{} (mode=strict; failing startup)", message);
      throw new IllegalStateException(message);
    }
  }

  private boolean isWarnOnly() {
    if (!"strict".equalsIgnoreCase(claudeProperties.validation().mode())) {
      return true;
    }
    for (String profile : environment.getActiveProfiles()) {
      if (WARN_ONLY_PROFILES.contains(profile.toLowerCase())) {
        log.info(
            "Pinning startup validation to warn-only for profile '{}', overriding claude.validation.mode=strict",
            profile);
        return true;
      }
    }
    return false;
  }

  private List<String> collectProblems() {
    List<String> problems = new ArrayList<>();
    checkPath(problems, "claude.org-rules-path", claudeProperties.orgRulesPath());
    checkPath(problems, "claude.project-rules-path", claudeProperties.projectRulesPath());
    return problems;
  }

  private void checkPath(List<String> problems, String propertyName, String location) {
    if (location == null || location.isBlank() || location.startsWith("classpath:")) {
      return;
    }
    Path resolved = location.startsWith("file:") ? Path.of(URI.create(location)) : Path.of(location);
    if (!resolved.isAbsolute()) {
      resolved = appProperties.repoRootPath().resolve(resolved);
    }
    if (!Files.exists(resolved)) {
      problems.add(propertyName + " ('" + location + "') resolves to a non-existent path: " + resolved);
    }
  }
}

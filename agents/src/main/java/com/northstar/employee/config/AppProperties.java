package com.northstar.employee.config;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Phase 0 Work Item 5: explicit repo-root path base, replacing the fragile
 * {@code System.getProperty("user.dir")}-relative fallback previously scattered across
 * {@link ContextLoader}. Defaults to the JVM working directory so leaving {@code app.repo-root}
 * unset changes nothing in existing deployments.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String repoRoot) {
  public AppProperties {
    repoRoot = (repoRoot == null || repoRoot.isBlank()) ? System.getProperty("user.dir", ".") : repoRoot;
  }

  public Path repoRootPath() {
    return Path.of(repoRoot).toAbsolutePath().normalize();
  }
}

package com.northstar.employee.tool;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Known skill names, derived from subdirectory names under {@code claude.router.skills-path}
 * (the current {@code .claude/skills/<name>/SKILL.md} layout). Deliberately independent of the
 * {@link SkillRegistry} (Phase 2 WP1), which targets the same layout but loads full definitions
 * and applies the {@code claude.skills.domain-allowlist} filter this name-only source does not.
 */
@Component
public class SkillDefinitionSource implements DefinitionSource {
  private static final Logger log = LoggerFactory.getLogger(SkillDefinitionSource.class);

  private final AppProperties appProperties;
  private final ClaudeProperties claudeProperties;

  // Architecture Review Must Fix #6: RoutingValidator calls knownNames() on every classification;
  // cache the result after first load instead of re-scanning the directory each time. Lazily
  // populated (not @PostConstruct) so it also caches correctly for tests that construct this bean
  // directly with `new`.
  private volatile Set<String> cache;

  public SkillDefinitionSource(AppProperties appProperties, ClaudeProperties claudeProperties) {
    this.appProperties = appProperties;
    this.claudeProperties = claudeProperties;
  }

  @Override
  public Set<String> knownNames() {
    Set<String> loaded = cache;
    if (loaded == null) {
      synchronized (this) {
        loaded = cache;
        if (loaded == null) {
          loaded = load();
          cache = loaded;
        }
      }
    }
    return loaded;
  }

  private Set<String> load() {
    Path dir = appProperties.repoRootPath().resolve(claudeProperties.router().skillsPath());
    if (!Files.isDirectory(dir)) {
      log.warn("Skill definitions directory not found: {}", dir);
      return Set.of();
    }
    try (Stream<Path> stream = Files.list(dir)) {
      return stream
          .filter(Files::isDirectory)
          .map(path -> path.getFileName().toString())
          .collect(Collectors.toUnmodifiableSet());
    } catch (IOException e) {
      log.warn("Failed to list skill definitions directory '{}': {}", dir, e.getMessage());
      return Set.of();
    }
  }
}

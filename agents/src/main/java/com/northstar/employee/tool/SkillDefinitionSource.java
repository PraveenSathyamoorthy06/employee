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
 * deprecated {@code SkillRegistry}, whose flat-file parsing no longer matches this layout.
 */
@Component
public class SkillDefinitionSource implements DefinitionSource {
  private static final Logger log = LoggerFactory.getLogger(SkillDefinitionSource.class);

  private final AppProperties appProperties;
  private final ClaudeProperties claudeProperties;

  public SkillDefinitionSource(AppProperties appProperties, ClaudeProperties claudeProperties) {
    this.appProperties = appProperties;
    this.claudeProperties = claudeProperties;
  }

  @Override
  public Set<String> knownNames() {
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

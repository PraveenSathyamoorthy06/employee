package com.northstar.employee.tool;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Known agent names, derived from {@code *.agent.md} filenames under {@code claude.router.agents-path}. */
@Component
public class AgentDefinitionSource implements DefinitionSource {
  private static final Logger log = LoggerFactory.getLogger(AgentDefinitionSource.class);
  private static final String SUFFIX = ".agent.md";

  private final AppProperties appProperties;
  private final ClaudeProperties claudeProperties;

  public AgentDefinitionSource(AppProperties appProperties, ClaudeProperties claudeProperties) {
    this.appProperties = appProperties;
    this.claudeProperties = claudeProperties;
  }

  @Override
  public Set<String> knownNames() {
    Path dir = appProperties.repoRootPath().resolve(claudeProperties.router().agentsPath());
    if (!Files.isDirectory(dir)) {
      log.warn("Agent definitions directory not found: {}", dir);
      return Set.of();
    }
    try (Stream<Path> stream = Files.list(dir)) {
      return stream
          .map(path -> path.getFileName().toString())
          .filter(name -> name.endsWith(SUFFIX))
          .map(name -> name.substring(0, name.length() - SUFFIX.length()))
          .collect(java.util.stream.Collectors.toUnmodifiableSet());
    } catch (IOException e) {
      log.warn("Failed to list agent definitions directory '{}': {}", dir, e.getMessage());
      return Set.of();
    }
  }
}

package com.northstar.employee.tool;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.model.AgentDefinition;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Phase 2 WP1: loads {@code .claude/agents/*.agent.md} frontmatter into {@link AgentDefinition}
 * records, keyed by each file's real {@code name} field (never the {@code catalog/agents.md}
 * {@code -agent}-suffixed names, which do not match agent frontmatter — see ArchDiscovery
 * finding). Deliberately has no dependency on {@code RoutingValidator}, {@code IntentRouterService},
 * or any {@code orchestration}/{@code service} package: it is a pure file-backed lookup, independent
 * of {@link AgentDefinitionSource} (which only needs names, not full definitions) and of any
 * routing/orchestration consumer that may be wired against it in a later phase.
 */
@Component
public class AgentRegistry {
  private static final Logger log = LoggerFactory.getLogger(AgentRegistry.class);
  private static final String SUFFIX = ".agent.md";

  private final AppProperties appProperties;
  private final ClaudeProperties claudeProperties;

  // Architecture Review Must Fix #6: cache the parsed definitions after first load instead of
  // re-scanning and re-parsing the directory on every call. Lazily populated (not @PostConstruct)
  // so it also caches correctly for tests that construct this bean directly with `new`.
  private volatile List<AgentDefinition> cache;

  public AgentRegistry(AppProperties appProperties, ClaudeProperties claudeProperties) {
    this.appProperties = appProperties;
    this.claudeProperties = claudeProperties;
  }

  public List<AgentDefinition> findAll() {
    List<AgentDefinition> loaded = cache;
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

  private List<AgentDefinition> load() {
    Path dir = appProperties.repoRootPath().resolve(claudeProperties.router().agentsPath());
    if (!Files.isDirectory(dir)) {
      log.warn("Agent definitions directory not found: {}", dir);
      return List.of();
    }

    try (Stream<Path> paths = Files.list(dir)) {
      return paths
          .filter(path -> path.getFileName().toString().endsWith(SUFFIX))
          .sorted()
          .map(AgentRegistry::parse)
          .flatMap(Optional::stream)
          .toList();
    } catch (IOException e) {
      log.warn("Failed to list agent definitions directory '{}': {}", dir, e.getMessage());
      return List.of();
    }
  }

  public Optional<AgentDefinition> findByName(String name) {
    if (name == null || name.isBlank()) {
      return Optional.empty();
    }
    return findAll().stream().filter(agent -> agent.name().equals(name)).findFirst();
  }

  private static Optional<AgentDefinition> parse(Path path) {
    try {
      String content = Files.readString(path, StandardCharsets.UTF_8);
      String frontMatter = FrontMatter.extract(content);
      if (frontMatter == null || frontMatter.isBlank()) {
        return Optional.empty();
      }

      String name = FrontMatter.readScalar(frontMatter, "name");
      String type = FrontMatter.readScalar(frontMatter, "type");
      if (name.isBlank() && type.isBlank()) {
        return Optional.empty();
      }

      return Optional.of(
          new AgentDefinition(
              name,
              type,
              FrontMatter.readScalar(frontMatter, "description"),
              FrontMatter.readList(frontMatter, "delegates_to"),
              FrontMatter.readList(frontMatter, "handoff_from"),
              FrontMatter.readList(frontMatter, "allowed_tools"),
              FrontMatter.readList(frontMatter, "restricted_tools"),
              FrontMatter.readBoolean(frontMatter, "is_default", false)));
    } catch (IOException e) {
      log.warn("Failed to parse agent definition '{}': {}", path, e.getMessage());
      return Optional.empty();
    }
  }
}

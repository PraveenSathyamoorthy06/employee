package com.northstar.employee.tool;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.model.ModeDefinition;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Phase 2 WP1: activation of the Phase 0-quarantined registry (see
 * docs/adr/0001-mode-skill-registry-activation.md). Loads {@code .claude/modes/*.md} frontmatter
 * into {@link ModeDefinition} records. The glob and parsing logic are unchanged from the
 * quarantined class — the real {@code .claude/modes/} layout was already flat {@code *.md} files,
 * so no path repair was needed here (unlike {@link SkillRegistry}). {@code loadForRoute(ToolRoute)}
 * was dropped on activation: it coupled this registry to {@code Tool}/{@code ToolRoute}, which
 * belong to the routing layer this registry must stay independent of.
 */
@Component
public class ModeRegistry {
  private static final Logger log = LoggerFactory.getLogger(ModeRegistry.class);
  private static final String SUFFIX = ".md";

  private final AppProperties appProperties;
  private final ClaudeProperties claudeProperties;

  // Architecture Review Must Fix #6: cache the parsed definitions after first load instead of
  // re-scanning and re-parsing the directory on every call. Lazily populated (not @PostConstruct)
  // so it also caches correctly for tests that construct this bean directly with `new`.
  private volatile List<ModeDefinition> cache;

  public ModeRegistry(AppProperties appProperties, ClaudeProperties claudeProperties) {
    this.appProperties = appProperties;
    this.claudeProperties = claudeProperties;
  }

  public List<ModeDefinition> findAll() {
    List<ModeDefinition> loaded = cache;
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

  private List<ModeDefinition> load() {
    Path dir = appProperties.repoRootPath().resolve(claudeProperties.router().modesPath());
    if (!Files.isDirectory(dir)) {
      log.warn("Mode definitions directory not found: {}", dir);
      return List.of();
    }

    try (Stream<Path> paths = Files.list(dir)) {
      return paths
          .filter(path -> path.getFileName().toString().endsWith(SUFFIX))
          .sorted()
          .map(ModeRegistry::parse)
          .flatMap(Optional::stream)
          .toList();
    } catch (IOException e) {
      log.warn("Failed to list mode definitions directory '{}': {}", dir, e.getMessage());
      return List.of();
    }
  }

  public Optional<ModeDefinition> findByName(String name) {
    if (name == null || name.isBlank()) {
      return Optional.empty();
    }
    return findAll().stream().filter(mode -> mode.name().equals(name)).findFirst();
  }

  private static Optional<ModeDefinition> parse(Path path) {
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
          new ModeDefinition(
              name, type, FrontMatter.readScalar(frontMatter, "description"), readDefaults(frontMatter)));
    } catch (IOException e) {
      log.warn("Failed to parse mode definition '{}': {}", path, e.getMessage());
      return Optional.empty();
    }
  }

  private static Map<String, Object> readDefaults(String frontMatter) {
    String marker = "defaults:";
    int startIndex = frontMatter.indexOf(marker);
    if (startIndex < 0) {
      return Map.of();
    }
    int afterLine = frontMatter.indexOf("\n", startIndex + marker.length());
    if (afterLine < 0) {
      return Map.of();
    }

    Map<String, Object> defaults = new LinkedHashMap<>();
    String remainder = frontMatter.substring(startIndex + marker.length() + 1);
    List<String> lines = new ArrayList<>(List.of(remainder.split("\\R")));
    for (String line : lines) {
      int index = line.indexOf(':');
      if (index > 0) {
        String key = line.substring(0, index).trim();
        String value = line.substring(index + 1).trim();
        if (!key.isEmpty()) {
          defaults.put(key, value);
        }
      }
    }
    return defaults;
  }
}

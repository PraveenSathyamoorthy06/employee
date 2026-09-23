package com.northstar.employee.tool;

import com.northstar.employee.config.AppProperties;
import com.northstar.employee.config.ClaudeProperties;
import com.northstar.employee.model.SkillDefinition;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Phase 2 WP1: repair and activation of the Phase 0-quarantined registry (see
 * docs/adr/0001-mode-skill-registry-activation.md). Two fixes over the quarantined class:
 *
 * <ol>
 *   <li>Glob repair — targets {@code .claude/skills/<name>/SKILL.md} (a directory per skill),
 *       matching the layout the skill tree has actually moved to; the old {@code .claude/skills/*.md}
 *       glob returned zero results against it.
 *   <li>Domain allowlist — {@code .claude/skills/} also holds the 12 architecture-discovery
 *       meta-skills (see {@code catalog/skills.md}), which are not Northstar HR business skills
 *       and must never surface through this registry. {@code findAll()}/{@code findByName} filter
 *       against {@code claude.skills.domain-allowlist} (see {@link ClaudeProperties.Skills}) rather
 *       than a hardcoded name list in Java, so adding a new HR skill later is a config edit.
 * </ol>
 *
 * {@code loadForRoute(ToolRoute)} and the {@code TOOL_TO_SKILLS} map were dropped on activation:
 * they coupled this registry to {@code Tool}/{@code ToolRoute} and encoded a routing decision,
 * which belongs to the routing layer this registry must stay independent of.
 */
@Component
public class SkillRegistry {
  private static final Logger log = LoggerFactory.getLogger(SkillRegistry.class);
  private static final String SKILL_FILE = "SKILL.md";

  private final AppProperties appProperties;
  private final ClaudeProperties claudeProperties;

  // Architecture Review Must Fix #6: cache the parsed definitions after first load instead of
  // re-scanning and re-parsing the directory on every call. Lazily populated (not @PostConstruct)
  // so it also caches correctly for tests that construct this bean directly with `new`.
  private volatile List<SkillDefinition> cache;

  public SkillRegistry(AppProperties appProperties, ClaudeProperties claudeProperties) {
    this.appProperties = appProperties;
    this.claudeProperties = claudeProperties;
  }

  public List<SkillDefinition> findAll() {
    List<SkillDefinition> loaded = cache;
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

  private List<SkillDefinition> load() {
    Path dir = appProperties.repoRootPath().resolve(claudeProperties.router().skillsPath());
    if (!Files.isDirectory(dir)) {
      log.warn("Skill definitions directory not found: {}", dir);
      return List.of();
    }

    Set<String> allowlist = Set.copyOf(claudeProperties.skills().domainAllowlist());

    try (Stream<Path> paths = Files.list(dir)) {
      return paths
          .filter(Files::isDirectory)
          .filter(path -> allowlist.contains(path.getFileName().toString()))
          .sorted()
          .map(path -> path.resolve(SKILL_FILE))
          .filter(Files::isRegularFile)
          .map(SkillRegistry::parse)
          .flatMap(Optional::stream)
          .toList();
    } catch (IOException e) {
      log.warn("Failed to list skill definitions directory '{}': {}", dir, e.getMessage());
      return List.of();
    }
  }

  public Optional<SkillDefinition> findByName(String name) {
    if (name == null || name.isBlank()) {
      return Optional.empty();
    }
    return findAll().stream().filter(skill -> skill.name().equals(name)).findFirst();
  }

  private static Optional<SkillDefinition> parse(Path path) {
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

      List<String> tags = new ArrayList<>(FrontMatter.readList(frontMatter, "context"));
      if (tags.isEmpty()) {
        tags = FrontMatter.readList(frontMatter, "tags");
      }

      return Optional.of(
          new SkillDefinition(name, type, FrontMatter.readScalar(frontMatter, "description"), tags));
    } catch (IOException e) {
      log.warn("Failed to parse skill definition '{}': {}", path, e.getMessage());
      return Optional.empty();
    }
  }
}

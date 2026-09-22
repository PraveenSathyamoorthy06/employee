package com.northstar.employee.tool;

import com.northstar.employee.model.SkillDefinition;
import com.northstar.employee.model.ToolRoute;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quarantined (Phase 0, Work Item 4): not a Spring bean, no call sites anywhere in this
 * codebase. Parses {@code .claude/skills/*.md} frontmatter, which no longer matches the
 * current {@code .claude/skills/<name>/SKILL.md} directory layout — this class would need
 * updating before any future activation, not just wiring. Kept as reference rather than
 * deleted; see docs/adr/0001-mode-skill-registry-activation.md.
 */
@Deprecated
public class SkillRegistry {
  private static final Map<String, List<String>> TOOL_TO_SKILLS = new LinkedHashMap<>();

  static {
    TOOL_TO_SKILLS.put("get_department_info", List.of("reporting", "manager-insights", "org-comparison"));
    TOOL_TO_SKILLS.put("search_employee", List.of("employee-search", "manager-insights"));
    TOOL_TO_SKILLS.put("get_open_position", List.of("reporting", "workforce-analytics"));
  }

  public List<SkillDefinition> load() {
    Path root = resolveRoot(".claude", "skills");
    if (!Files.isDirectory(root)) {
      return List.of();
    }

    List<SkillDefinition> skills = new ArrayList<>();
    try (var paths = Files.list(root)) {
      paths.filter(path -> path.getFileName().toString().endsWith(".md"))
          .sorted()
          .forEach(path -> parseSkill(path).ifPresent(skills::add));
    } catch (IOException ignored) {
      return List.of();
    }
    return List.copyOf(skills);
  }

  public List<SkillDefinition> loadForRoute(ToolRoute route) {
    if (route == null || route.tools() == null || route.tools().isEmpty()) {
      return load();
    }

    List<String> selectedSkillNames = new ArrayList<>();
    for (Tool tool : route.tools()) {
      List<String> matches = TOOL_TO_SKILLS.getOrDefault(tool.getName(), List.of());
      for (String skillName : matches) {
        if (!selectedSkillNames.contains(skillName)) {
          selectedSkillNames.add(skillName);
        }
      }
    }

    List<SkillDefinition> loaded = load();
    if (selectedSkillNames.isEmpty()) {
      return loaded;
    }

    return loaded.stream()
        .filter(skill -> selectedSkillNames.contains(skill.name().toLowerCase(Locale.ROOT)))
        .toList();
  }

  private static Path resolveRoot(String... segments) {
    Path base = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
    Path current = base;
    for (String segment : segments) {
      current = current.resolve(segment);
    }
    return current;
  }

  private static java.util.Optional<SkillDefinition> parseSkill(Path path) {
    try {
      String content = Files.readString(path, StandardCharsets.UTF_8);
      String frontMatter = extractFrontMatter(content);
      if (frontMatter == null || frontMatter.isBlank()) {
        return java.util.Optional.empty();
      }

      String name = readProperty(frontMatter, "name");
      String type = readProperty(frontMatter, "type");
      String description = readProperty(frontMatter, "description");
      String contextText = readProperty(frontMatter, "context");
      List<String> tags = new ArrayList<>();
      if (contextText != null && !contextText.isBlank()) {
        String[] parts = contextText.replace("[", "").replace("]", "").split(",");
        for (String part : parts) {
          String value = part.trim();
          if (!value.isEmpty()) {
            tags.add(value);
          }
        }
      }

      if (name.isBlank() && type.isBlank()) {
        return java.util.Optional.empty();
      }

      return java.util.Optional.of(new SkillDefinition(name, type, description, tags));
    } catch (IOException ignored) {
      return java.util.Optional.empty();
    }
  }

  private static String extractFrontMatter(String content) {
    if (!content.startsWith("---")) {
      return null;
    }
    int end = content.indexOf("\n---", 4);
    if (end < 0) {
      return null;
    }
    return content.substring(4, end);
  }

  private static String readProperty(String frontMatter, String key) {
    Pattern pattern = Pattern.compile("(?m)^" + Pattern.quote(key) + ":\\s*(.*)$");
    Matcher matcher = pattern.matcher(frontMatter);
    if (!matcher.find()) {
      return "";
    }
    return matcher.group(1).trim();
  }
}
